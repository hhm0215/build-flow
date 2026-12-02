package com.buildflow.estimate.domain.draft.service;

import com.buildflow.estimate.global.exception.BusinessException;
import com.buildflow.estimate.global.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * 사진 원본 보관소. 파일 이름은 내용 SHA-256이라 같은 사진은 한 번만 저장되고, 이미 있는 파일은 덮어쓰지 않는다.
 * 임시 파일에 쓴 뒤 원자적으로 옮겨 중간에 끊겨도 반쯤 쓴 원본이 남지 않게 한다. 사용자 파일 이름은 경로에 쓰지 않는다.
 */
@Slf4j
@Component
public class PhotoStorage {

    private final Path root;

    public PhotoStorage(@Value("${estimate.photo.storage-dir:./data/estimate-photos}") String root) {
        this.root = Path.of(root).toAbsolutePath().normalize();
    }

    public static String sha256(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 원본을 보관하고 보관소 기준 상대 경로(예: "ab/abcdef….jpg")를 돌려준다. */
    public String store(byte[] data, String sha256, String mediaType) {
        String ext = switch (mediaType) {
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            default -> "jpg";
        };
        String relative = sha256.substring(0, 2) + "/" + sha256 + "." + ext;
        Path target = root.resolve(relative).normalize();
        if (!target.startsWith(root)) {
            throw new BusinessException(ErrorCode.PHOTO_STORAGE_FAILED);
        }
        try {
            Files.createDirectories(target.getParent());
            if (Files.exists(target)) {
                return relative;
            }
            Path tmp = Files.createTempFile(target.getParent(), ".upload-", ".tmp");
            try {
                Files.write(tmp, data);
                try {
                    Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(tmp, target);
                } catch (FileAlreadyExistsException e) {
                    // 같은 사진이 동시에 올라온 경우: 내용이 같으므로 기존 파일 유지
                }
            } finally {
                Files.deleteIfExists(tmp);
            }
            return relative;
        } catch (IOException e) {
            log.error("사진 원본 보관 실패");
            throw new BusinessException(ErrorCode.PHOTO_STORAGE_FAILED);
        }
    }
}
