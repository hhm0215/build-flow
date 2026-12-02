package com.buildflow.estimate.domain.draft.service;

import com.buildflow.estimate.domain.draft.dto.PhotoDraftItemResponse.PriceSource;
import com.buildflow.estimate.domain.draft.dto.PhotoDraftResponse;
import com.buildflow.estimate.domain.draft.entity.EstimatePhotoDraft;
import com.buildflow.estimate.domain.draft.entity.PhotoDraftStatus;
import com.buildflow.estimate.domain.draft.repository.EstimatePhotoDraftRepository;
import com.buildflow.estimate.global.exception.BusinessException;
import com.buildflow.estimate.global.exception.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PhotoDraftServiceTest {

    @TempDir
    Path tempDir;

    private EstimatePhotoDraftRepository repository;
    private final List<EstimatePhotoDraft> saved = new ArrayList<>();

    private static final String GOOD_JSON =
            "{\"title\": \"성수동 카페\", \"items\": [{\"itemName\": \"강화유리 12T\", \"unit\": \"㎡\", \"quantity\": 10},"
                    + " {\"itemName\": \"새 품목\", \"unit\": \"식\", \"quantity\": 1}]}";

    @BeforeEach
    void setUp() {
        repository = mock(EstimatePhotoDraftRepository.class);
        when(repository.save(any(EstimatePhotoDraft.class))).thenAnswer(inv -> {
            EstimatePhotoDraft d = inv.getArgument(0);
            if (!saved.contains(d)) {
                saved.add(d);
            }
            return d;
        });
        when(repository.findItemPriceRows()).thenReturn(List.of(
                new ItemPriceRow(5L, LocalDate.parse("2026-04-01"), "강화유리 12T", "㎡", new BigDecimal("160000"))));
    }

    private PhotoDraftService service(EstimatePhotoReader... readers) {
        return new PhotoDraftService(List.of(readers), repository,
                new PhotoStorage(tempDir.toString()), new ObjectMapper(), 0);
    }

    private static byte[] jpeg(int w, int h) throws IOException {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", out);
        return out.toByteArray();
    }

    private static MockMultipartFile upload(byte[] data) {
        return new MockMultipartFile("file", "../현장 사진.jpg", "image/jpeg", data);
    }

    @Test
    void 첫_판독기가_실패하면_다음_판독기로_넘어가고_과거_단가로_채운다() throws IOException {
        FakeReader claude = new FakeReader("claude", true, null, new IllegalStateException("거절"));
        FakeReader ollama = new FakeReader("ollama", true, GOOD_JSON, null);
        byte[] data = jpeg(40, 30);

        PhotoDraftResponse res = service(claude, ollama).createDraft(upload(data));

        assertThat(res.provider()).isEqualTo("ollama");
        assertThat(res.title()).isEqualTo("성수동 카페");
        assertThat(res.itemCount()).isEqualTo(2);
        assertThat(res.historyMatched()).isEqualTo(1);
        assertThat(res.needsPrice()).isEqualTo(1);
        assertThat(res.items().get(0).priceSource()).isEqualTo(PriceSource.HISTORY);
        assertThat(res.items().get(0).amount()).isEqualByComparingTo("1600000");
        assertThat(res.fileName()).isEqualTo("현장 사진.jpg");

        EstimatePhotoDraft draft = saved.get(0);
        assertThat(draft.getStatus()).isEqualTo(PhotoDraftStatus.SUCCESS);
        assertThat(draft.getProvider()).isEqualTo("ollama");
        assertThat(draft.getRawResponse()).isEqualTo(GOOD_JSON);
        // 원본은 내용 SHA-256 이름으로 그대로 보관
        String sha = PhotoStorage.sha256(data);
        assertThat(draft.getSha256()).isEqualTo(sha);
        assertThat(Files.readAllBytes(tempDir.resolve(draft.getStoredPath()))).isEqualTo(data);
        assertThat(draft.getStoredPath()).isEqualTo(sha.substring(0, 2) + "/" + sha + ".jpg");
    }

    @Test
    void 키가_없는_판독기는_건너뛴다() throws IOException {
        FakeReader claude = new FakeReader("claude", false, GOOD_JSON, null);
        FakeReader ollama = new FakeReader("ollama", true, GOOD_JSON, null);

        PhotoDraftResponse res = service(claude, ollama).createDraft(upload(jpeg(10, 10)));

        assertThat(res.provider()).isEqualTo("ollama");
        assertThat(claude.calls).isZero();
    }

    @Test
    void 모든_판독기가_연결_실패면_503_계열이고_실패가_기록된다() throws IOException {
        FakeReader ollama = new FakeReader("ollama", true, null, new RuntimeException("연결 거부"));

        assertThatThrownBy(() -> service(ollama).createDraft(upload(jpeg(10, 10))))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.PHOTO_READER_UNAVAILABLE);
        assertThat(saved.get(0).getStatus()).isEqualTo(PhotoDraftStatus.FAILED);
    }

    @Test
    void 응답은_왔지만_품목을_못_읽으면_422_계열이고_원문은_보존된다() throws IOException {
        FakeReader ollama = new FakeReader("ollama", true, "{\"title\": \"x\", \"items\": []}", null);

        assertThatThrownBy(() -> service(ollama).createDraft(upload(jpeg(10, 10))))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.PHOTO_READ_FAILED);
        assertThat(saved.get(0).getRawResponse()).contains("items");
    }

    @Test
    void 사진이_아니면_저장하지_않고_거절한다() {
        MockMultipartFile fake = new MockMultipartFile("file", "a.jpg", "image/jpeg", "not an image at all".getBytes());

        assertThatThrownBy(() -> service(new FakeReader("ollama", true, GOOD_JSON, null)).createDraft(fake))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_PHOTO_FORMAT);
        assertThat(saved).isEmpty();
    }

    @Test
    void 큰_사진은_판독용_사본만_줄이고_원본은_그대로_보관한다() throws IOException {
        FakeReader ollama = new FakeReader("ollama", true, GOOD_JSON, null);
        byte[] data = jpeg(4000, 3000);

        service(ollama).createDraft(upload(data));

        BufferedImage sent = ImageIO.read(new java.io.ByteArrayInputStream(ollama.lastImage));
        assertThat(Math.max(sent.getWidth(), sent.getHeight())).isEqualTo(PhotoImages.MAX_SIDE);
        assertThat(Files.readAllBytes(tempDir.resolve(saved.get(0).getStoredPath()))).isEqualTo(data);
    }

    @Test
    void 다른_사진을_읽는_중이면_기다리다_429_계열로_거절한다() throws Exception {
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        EstimatePhotoReader slow = new FakeReader("ollama", true, GOOD_JSON, null) {
            @Override
            public String read(byte[] image, String mediaType) {
                entered.countDown();
                try {
                    release.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return GOOD_JSON;
            }
        };
        PhotoDraftService svc = service(slow);
        byte[] data = jpeg(10, 10);
        AtomicReference<Throwable> firstError = new AtomicReference<>();
        Thread first = new Thread(() -> {
            try {
                svc.createDraft(upload(data));
            } catch (Throwable t) {
                firstError.set(t);
            }
        });
        first.start();
        entered.await();

        assertThatThrownBy(() -> svc.createDraft(upload(data)))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.PHOTO_READER_BUSY);

        release.countDown();
        first.join();
        assertThat(firstError.get()).isNull();
    }

    @Test
    void 기록용_파일_이름은_경로와_제어문자를_뺀다() {
        assertThat(PhotoDraftService.safeFileName("C:\\Users\\a\\..\\견적\u0000.jpg")).isEqualTo("견적.jpg");
        assertThat(PhotoDraftService.safeFileName("/")).isNull();
    }

    static class FakeReader implements EstimatePhotoReader {
        private final String provider;
        private final boolean available;
        private final String response;
        private final RuntimeException error;
        int calls;
        byte[] lastImage;

        FakeReader(String provider, boolean available, String response, RuntimeException error) {
            this.provider = provider;
            this.available = available;
            this.response = response;
            this.error = error;
        }

        @Override
        public String provider() {
            return provider;
        }

        @Override
        public String model() {
            return provider + "-model";
        }

        @Override
        public boolean available() {
            return available;
        }

        @Override
        public String read(byte[] image, String mediaType) {
            calls++;
            lastImage = image;
            if (error != null) {
                throw error;
            }
            return response;
        }
    }
}
