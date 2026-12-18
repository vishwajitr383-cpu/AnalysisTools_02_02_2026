package com.careerportal.app.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AiModelClient {
    private final RestClient restClient = RestClient.builder().build();
    private final String provider;
    private final String ollamaUrl;
    private final String ollamaModel;
    private final String openAiKey;
    private final String openAiModel;
    private final String geminiKey;
    private final String geminiModel;
    private final String anthropicKey;
    private final String anthropicModel;

    public AiModelClient(
            @Value("${careerportal.ai.provider}") String provider,
            @Value("${careerportal.ai.ollama.url}") String ollamaUrl,
            @Value("${careerportal.ai.ollama.model}") String ollamaModel,
            @Value("${careerportal.ai.openai.api-key}") String openAiKey,
            @Value("${careerportal.ai.openai.model}") String openAiModel,
            @Value("${careerportal.ai.gemini.api-key}") String geminiKey,
            @Value("${careerportal.ai.gemini.model}") String geminiModel,
            @Value("${careerportal.ai.anthropic.api-key}") String anthropicKey,
            @Value("${careerportal.ai.anthropic.model}") String anthropicModel
    ) {
        this.provider = provider.trim().toLowerCase();
        this.ollamaUrl = ollamaUrl;
        this.ollamaModel = ollamaModel;
        this.openAiKey = openAiKey;
        this.openAiModel = openAiModel;
        this.geminiKey = geminiKey;
        this.geminiModel = geminiModel;
        this.anthropicKey = anthropicKey;
        this.anthropicModel = anthropicModel;
    }

    public String provider() {
        return provider;
    }

    public Optional<String> generate(String prompt) {
        return switch (provider) {
            case "local", "tfidf" -> Optional.empty();
            case "ollama" -> Optional.of(generateOllama(prompt));
            case "openai", "chatgpt" -> Optional.of(generateOpenAi(prompt));
            case "gemini" -> Optional.of(generateGemini(prompt));
            case "anthropic", "claude" -> Optional.of(generateAnthropic(prompt));
            default -> throw new IllegalStateException("Unsupported AI provider: " + provider);
        };
    }

    private String generateOllama(String prompt) {
        JsonNode response = restClient.post()
                .uri(ollamaUrl + "/api/chat")
                .body(Map.of(
                        "model", ollamaModel,
                        "messages", List.of(Map.of("role", "user", "content", prompt)),
                        "stream", false,
                        "format", "json"
                ))
                .retrieve()
                .body(JsonNode.class);
        return responseText(response, "message", "content");
    }

    private String generateOpenAi(String prompt) {
        requireKey(openAiKey, "OPENAI_API_KEY");
        JsonNode response = restClient.post()
                .uri("https://api.openai.com/v1/chat/completions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + openAiKey)
                .body(Map.of(
                        "model", openAiModel,
                        "messages", List.of(
                                Map.of("role", "system", "content", "Return only valid JSON."),
                                Map.of("role", "user", "content", prompt)
                        ),
                        "response_format", Map.of("type", "json_object")
                ))
                .retrieve()
                .body(JsonNode.class);
        return responseText(response, "choices", "0", "message", "content");
    }

    private String generateGemini(String prompt) {
        requireKey(geminiKey, "GEMINI_API_KEY");
        JsonNode response = restClient.post()
                .uri("https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent", geminiModel)
                .header("x-goog-api-key", geminiKey)
                .body(Map.of(
                        "contents", List.of(Map.of(
                                "parts", List.of(Map.of("text", prompt))
                        )),
                        "generationConfig", Map.of("responseMimeType", "application/json")
                ))
                .retrieve()
                .body(JsonNode.class);
        return responseText(response, "candidates", "0", "content", "parts", "0", "text");
    }

    private String generateAnthropic(String prompt) {
        requireKey(anthropicKey, "ANTHROPIC_API_KEY");
        JsonNode response = restClient.post()
                .uri("https://api.anthropic.com/v1/messages")
                .header("x-api-key", anthropicKey)
                .header("anthropic-version", "2023-06-01")
                .body(Map.of(
                        "model", anthropicModel,
                        "max_tokens", 1200,
                        "system", "Return only a JSON object with strengths, gaps, and suggestions arrays.",
                        "messages", List.of(Map.of("role", "user", "content", prompt))
                ))
                .retrieve()
                .body(JsonNode.class);
        return responseText(response, "content", "0", "text");
    }

    private String responseText(JsonNode root, String... path) {
        JsonNode node = root;
        for (String segment : path) {
            node = segment.chars().allMatch(Character::isDigit)
                    ? node.path(Integer.parseInt(segment))
                    : node.path(segment);
        }
        if (node.isMissingNode() || node.isNull() || node.asText().isBlank()) {
            throw new IllegalStateException("AI provider returned an empty response.");
        }
        return node.asText();
    }

    private void requireKey(String key, String environmentVariable) {
        if (key == null || key.isBlank()) {
            throw new IllegalStateException(
                    "Set " + environmentVariable + " to enable the configured AI provider."
            );
        }
    }
}
