package com.buildflow.estimate.domain.draft.service;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * 로컬 Ollama 비전 모델로 사진을 읽는다. 사진이 외부로 나가지 않는 기본 판독기이며, 클라우드 판독기가 없거나 실패하면 이것을 쓴다.
 */
@Component
@Order(2)
public class OllamaPhotoReader implements EstimatePhotoReader {

    private final WebClient ollamaWebClient;
    private final String model;
    private final int timeoutSeconds;
    private final String keepAlive;

    public OllamaPhotoReader(@Qualifier("ollamaWebClient") WebClient ollamaWebClient,
                             @Value("${ollama.api.vision-model:qwen2.5vl:3b}") String model,
                             @Value("${ollama.api.vision-timeout:180}") int timeoutSeconds,
                             @Value("${ollama.api.vision-keep-alive:2m}") String keepAlive) {
        this.ollamaWebClient = ollamaWebClient;
        this.model = model;
        this.timeoutSeconds = timeoutSeconds;
        this.keepAlive = keepAlive;
    }

    @Override
    public String provider() {
        return "ollama";
    }

    @Override
    public String model() {
        return model;
    }

    @Override
    public boolean available() {
        return model != null && !model.isBlank();
    }

    @Override
    public String read(byte[] image, String mediaType) {
        Map<String, Object> body = Map.of(
                "model", model,
                "stream", false,
                "format", "json",
                // 비전 모델(수 GB)이 판독 후 메모리에 오래 남지 않게 짧게 내린다(Ollama 기본 5분)
                "keep_alive", keepAlive,
                "options", Map.of("temperature", 0),
                "messages", List.of(Map.of(
                        "role", "user",
                        "content", PhotoReadParser.PROMPT,
                        "images", List.of(Base64.getEncoder().encodeToString(image)))));
        ChatResponse response = ollamaWebClient.post()
                .uri("/api/chat")
                .bodyValue(body)
                .retrieve()
                .bodyToMono(ChatResponse.class)
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .block();
        if (response == null || response.getMessage() == null || response.getMessage().getContent() == null) {
            throw new IllegalStateException("Ollama 응답 본문이 비어 있음");
        }
        return response.getMessage().getContent();
    }

    @Getter
    static class ChatResponse {
        private Message message;

        @Getter
        static class Message {
            private String content;
        }
    }
}
