package com.buildflow.estimate.domain.draft.service;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.Base64ImageSource;
import com.anthropic.models.messages.ContentBlockParam;
import com.anthropic.models.messages.ImageBlockParam;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.TextBlock;
import com.anthropic.models.messages.TextBlockParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Claude API로 사진을 읽는다. {@code CLAUDE_API_KEY}가 비어 있으면 비활성(사진을 외부로 보내지 않음).
 * 키가 있으면 로컬 모델보다 먼저 시도하고, 실패·거절이면 호출자가 로컬 판독기로 넘어간다.
 */
@Component
@Order(1)
public class ClaudePhotoReader implements EstimatePhotoReader {

    private final String apiKey;
    private final String model;
    private final int timeoutSeconds;
    private volatile AnthropicClient client;

    public ClaudePhotoReader(@Value("${claude.api.key:}") String apiKey,
                             @Value("${claude.api.vision-model:claude-opus-5-5}") String model,
                             @Value("${claude.api.timeout:120}") int timeoutSeconds) {
        this.apiKey = apiKey == null ? "" : apiKey.strip();
        this.model = model;
        this.timeoutSeconds = timeoutSeconds;
    }

    @Override
    public String provider() {
        return "claude";
    }

    @Override
    public String model() {
        return model;
    }

    @Override
    public boolean available() {
        return !apiKey.isEmpty();
    }

    @Override
    public String read(byte[] image, String mediaType) {
        MessageCreateParams params = MessageCreateParams.builder()
                .model(model)
                .maxTokens(16000L)
                .addUserMessageOfContentBlockParams(List.of(
                        ContentBlockParam.ofImage(ImageBlockParam.builder()
                                .source(Base64ImageSource.builder()
                                        .data(Base64.getEncoder().encodeToString(image))
                                        .mediaType(mediaTypeOf(mediaType))
                                        .build())
                                .build()),
                        ContentBlockParam.ofText(TextBlockParam.builder().text(PhotoReadParser.PROMPT).build())))
                .build();
        Message message = client().messages().create(params);
        if (message.stopReason().filter(StopReason.REFUSAL::equals).isPresent()) {
            throw new IllegalStateException("Claude가 판독을 거절함");
        }
        String text = message.content().stream()
                .flatMap(block -> block.text().stream())
                .map(TextBlock::text)
                .collect(Collectors.joining("\n"));
        if (text.isBlank()) {
            throw new IllegalStateException("Claude 응답 본문이 비어 있음");
        }
        return text;
    }

    private AnthropicClient client() {
        AnthropicClient c = client;
        if (c == null) {
            synchronized (this) {
                c = client;
                if (c == null) {
                    c = AnthropicOkHttpClient.builder()
                            .apiKey(apiKey)
                            .timeout(Duration.ofSeconds(timeoutSeconds))
                            .maxRetries(1)
                            .build();
                    client = c;
                }
            }
        }
        return c;
    }

    private static Base64ImageSource.MediaType mediaTypeOf(String mediaType) {
        return switch (mediaType) {
            case "image/png" -> Base64ImageSource.MediaType.IMAGE_PNG;
            case "image/webp" -> Base64ImageSource.MediaType.IMAGE_WEBP;
            default -> Base64ImageSource.MediaType.IMAGE_JPEG;
        };
    }
}
