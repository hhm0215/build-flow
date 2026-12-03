package com.buildflow.estimate.domain.draft.service;

import com.buildflow.estimate.domain.draft.dto.PhotoDraftItemResponse;
import com.buildflow.estimate.domain.draft.dto.PhotoDraftItemResponse.PriceSource;
import com.buildflow.estimate.domain.draft.dto.PhotoDraftResponse;
import com.buildflow.estimate.domain.draft.entity.EstimatePhotoDraft;
import com.buildflow.estimate.domain.draft.repository.EstimatePhotoDraftRepository;
import com.buildflow.estimate.global.exception.BusinessException;
import com.buildflow.estimate.global.exception.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * 사진 → 견적 초안. 원본을 먼저 보관·기록한 뒤 판독기(Claude가 설정돼 있으면 Claude, 아니면·실패하면 로컬 Ollama)를
 * 순서대로 시도하고, 읽은 품목을 과거 견적 단가 사전으로 채운다. 판독은 오래 걸리므로 DB 트랜잭션 밖에서 하고,
 * 동시에 한 장만 처리해 로컬 모델 메모리 폭주를 막는다. 결과는 견적이 아니라 작성 화면에 채울 값이다.
 */
@Slf4j
@Service
public class PhotoDraftService {

    static final long MAX_BYTES = 10L * 1024 * 1024;

    private final List<EstimatePhotoReader> readers;
    private final EstimatePhotoDraftRepository draftRepository;
    private final PhotoStorage storage;
    private final ObjectMapper objectMapper;
    private final Semaphore readSlot = new Semaphore(1);
    private final long waitSeconds;

    public PhotoDraftService(List<EstimatePhotoReader> readers,
                             EstimatePhotoDraftRepository draftRepository,
                             PhotoStorage storage,
                             ObjectMapper objectMapper,
                             @Value("${estimate.photo.busy-wait-seconds:5}") long waitSeconds) {
        this.readers = readers;
        this.draftRepository = draftRepository;
        this.storage = storage;
        this.objectMapper = objectMapper;
        this.waitSeconds = waitSeconds;
    }

    public PhotoDraftResponse createDraft(MultipartFile file) {
        byte[] data = readUpload(file);
        String mediaType = PhotoImages.detectMediaType(data)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_PHOTO_FORMAT));

        if (!acquire()) {
            throw new BusinessException(ErrorCode.PHOTO_READER_BUSY);
        }
        try {
            String sha256 = PhotoStorage.sha256(data);
            String storedPath = storage.store(data, sha256, mediaType);
            EstimatePhotoDraft draft = draftRepository.save(EstimatePhotoDraft.builder()
                    .originalFilename(safeFileName(file.getOriginalFilename()))
                    .contentType(mediaType)
                    .sizeBytes((long) data.length)
                    .sha256(sha256)
                    .storedPath(storedPath)
                    .build());
            log.info("사진 견적 초안 시작: draftId={}, 크기={}B", draft.getId(), data.length);
            return read(draft, PhotoImages.prepareForReading(data, mediaType));
        } finally {
            readSlot.release();
        }
    }

    private PhotoDraftResponse read(EstimatePhotoDraft draft, PhotoImages.Prepared image) {
        boolean anyResponded = false;
        String lastProvider = null;
        String lastModel = null;
        String lastRaw = null;
        for (EstimatePhotoReader reader : readers) {
            if (!reader.available()) {
                continue;
            }
            lastProvider = reader.provider();
            lastModel = reader.model();
            String raw;
            try {
                raw = reader.read(image.data(), image.mediaType());
            } catch (RuntimeException e) {
                // 예외 메시지에 요청 내용·키가 섞일 수 있어 종류만 남긴다
                log.warn("사진 판독 실패: draftId={}, 제공자={}, 오류={}", draft.getId(), reader.provider(),
                        e.getClass().getSimpleName());
                continue;
            }
            anyResponded = true;
            lastRaw = raw;
            Optional<PhotoReadParser.Parsed> parsed = PhotoReadParser.parse(raw, objectMapper);
            if (parsed.isEmpty() || parsed.get().items().isEmpty()) {
                log.warn("사진 판독 결과 해석 실패: draftId={}, 제공자={}", draft.getId(), reader.provider());
                continue;
            }
            PriceDictionary dictionary = PriceDictionary.from(draftRepository.findItemPriceRows());
            List<PhotoDraftItemResponse> items = PhotoDraftAssembler.assemble(parsed.get().items(), dictionary);
            if (items.isEmpty()) {
                continue;
            }
            draft.succeed(reader.provider(), reader.model(), raw, items.size());
            draftRepository.save(draft);
            log.info("사진 견적 초안 완료: draftId={}, 제공자={}, 품목={}개", draft.getId(), reader.provider(), items.size());
            return new PhotoDraftResponse(
                    draft.getId(),
                    draft.getOriginalFilename(),
                    parsed.get().title(),
                    reader.provider(),
                    reader.model(),
                    items.size(),
                    (int) items.stream().filter(i -> i.matchType() != null).count(),
                    (int) items.stream().filter(i -> i.priceSource() == PriceSource.NONE).count(),
                    dictionary.size(),
                    items);
        }
        String reason = anyResponded ? "품목을 읽지 못함" : "판독기 연결 실패";
        draft.fail(lastProvider, lastModel, lastRaw, reason);
        draftRepository.save(draft);
        throw new BusinessException(anyResponded ? ErrorCode.PHOTO_READ_FAILED : ErrorCode.PHOTO_READER_UNAVAILABLE);
    }

    private boolean acquire() {
        try {
            return readSlot.tryAcquire(waitSeconds, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static byte[] readUpload(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > MAX_BYTES) {
            throw new BusinessException(ErrorCode.INVALID_PHOTO_FORMAT);
        }
        try {
            byte[] data = file.getBytes();
            if (data.length == 0 || data.length > MAX_BYTES) {
                throw new BusinessException(ErrorCode.INVALID_PHOTO_FORMAT);
            }
            return data;
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INVALID_PHOTO_FORMAT);
        }
    }

    /** 기록용 파일 이름: 경로 부분과 제어 문자를 빼고 255자로 자른다. */
    public static String safeFileName(String name) {
        if (name == null) {
            return null;
        }
        String base = name.replace('\\', '/');
        base = base.substring(base.lastIndexOf('/') + 1).replaceAll("\\p{Cntrl}", "").strip();
        if (base.isEmpty()) {
            return null;
        }
        return base.length() <= 255 ? base : base.substring(0, 255);
    }
}
