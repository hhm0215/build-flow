package com.buildflow.estimate.domain.draft.service;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Optional;

/**
 * 업로드 사진의 형식 판별(파일 앞부분 서명)과 판독용 축소본 생성. 원본 바이트는 건드리지 않고 별도 사본만 만든다.
 */
public final class PhotoImages {

    /** 판독 모델에 보낼 긴 변 최대 픽셀. 휴대폰 원본(4000px 이상)을 줄여 속도·전송량을 낮춘다. */
    static final int MAX_SIDE = 2000;

    private PhotoImages() {
    }

    /** 서명으로 판별한 형식(image/jpeg, image/png, image/webp). 확장자·Content-Type은 믿지 않는다. */
    public static Optional<String> detectMediaType(byte[] data) {
        if (data == null || data.length < 12) {
            return Optional.empty();
        }
        if ((data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF) {
            return Optional.of("image/jpeg");
        }
        if ((data[0] & 0xFF) == 0x89 && data[1] == 'P' && data[2] == 'N' && data[3] == 'G') {
            return Optional.of("image/png");
        }
        if (data[0] == 'R' && data[1] == 'I' && data[2] == 'F' && data[3] == 'F'
                && data[8] == 'W' && data[9] == 'E' && data[10] == 'B' && data[11] == 'P') {
            return Optional.of("image/webp");
        }
        return Optional.empty();
    }

    /** 판독용 사본. JPEG/PNG는 긴 변이 기준보다 크면 줄여 JPEG로 다시 만들고, 그 외(WebP 등)는 원본 그대로 쓴다. */
    public static Prepared prepareForReading(byte[] data, String mediaType) {
        if (!"image/jpeg".equals(mediaType) && !"image/png".equals(mediaType)) {
            return new Prepared(data, mediaType);
        }
        try {
            BufferedImage src = ImageIO.read(new ByteArrayInputStream(data));
            if (src == null) {
                return new Prepared(data, mediaType);
            }
            int w = src.getWidth();
            int h = src.getHeight();
            int longSide = Math.max(w, h);
            if (longSide <= MAX_SIDE) {
                return new Prepared(data, mediaType);
            }
            double scale = (double) MAX_SIDE / longSide;
            int nw = Math.max(1, (int) Math.round(w * scale));
            int nh = Math.max(1, (int) Math.round(h * scale));
            BufferedImage dst = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = dst.createGraphics();
            try {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g.drawImage(src, 0, 0, nw, nh, java.awt.Color.WHITE, null);
            } finally {
                g.dispose();
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            if (!ImageIO.write(dst, "jpg", out)) {
                return new Prepared(data, mediaType);
            }
            return new Prepared(out.toByteArray(), "image/jpeg");
        } catch (IOException | RuntimeException e) {
            // 줄이기 실패는 판독을 막지 않는다(원본으로 시도)
            return new Prepared(data, mediaType);
        }
    }

    public record Prepared(byte[] data, String mediaType) {
    }
}
