package com.aidirector.screenplay.ai;

import com.aidirector.screenplay.api.dto.ConversionRequest;
import com.aidirector.screenplay.config.DeepSeekProperties;
import com.aidirector.screenplay.prompt.PromptBuilder;
import com.aidirector.screenplay.service.PreparedChapter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class DeepSeekClient {

    private final WebClient webClient;
    private final DeepSeekProperties properties;
    private final PromptBuilder promptBuilder;
    private final ObjectMapper objectMapper;
    private final DemoScreenplayFactory demoScreenplayFactory;

    public DeepSeekClient(
            WebClient deepSeekWebClient,
            DeepSeekProperties properties,
            PromptBuilder promptBuilder,
            ObjectMapper objectMapper,
            DemoScreenplayFactory demoScreenplayFactory
    ) {
        this.webClient = deepSeekWebClient;
        this.properties = properties;
        this.promptBuilder = promptBuilder;
        this.objectMapper = objectMapper;
        this.demoScreenplayFactory = demoScreenplayFactory;
    }

    public boolean isConfigured() {
        return properties.getApiKey() != null && !properties.getApiKey().isBlank();
    }

    public String generateScreenplayJson(ConversionRequest request, List<PreparedChapter> chapters) {
        if (!isConfigured()) {
            return demoScreenplayFactory.createDemoJson(request, chapters);
        }

        String model = request.safeOptions().safeUseFastModel() ? properties.getFastModel() : properties.getModel();
        return chatJson(model, promptBuilder.systemPrompt(), promptBuilder.screenplayGenerationPrompt(request, chapters), 0.35);
    }

    public String repairScreenplayJson(String invalidJson, String errors) {
        if (!isConfigured()) {
            throw new DeepSeekException("无法修复结构：未配置 DEEPSEEK_API_KEY");
        }
        return chatJson(properties.getFastModel(), promptBuilder.systemPrompt(), promptBuilder.repairPrompt(invalidJson, errors), 0.1);
    }

    private String chatJson(String model, String systemPrompt, String userPrompt, double temperature) {
        Map<String, Object> body = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                ),
                "temperature", temperature,
                "response_format", Map.of("type", "json_object")
        );

        String rawResponse;
        try {
            rawResponse = webClient.post()
                    .uri("/chat/completions")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block(Duration.ofSeconds(properties.getRequestTimeoutSeconds()));
        } catch (Exception ex) {
            throw new DeepSeekException("调用 DeepSeek API 失败", ex);
        }

        return extractContent(rawResponse);
    }

    private String extractContent(String rawResponse) {
        try {
            JsonNode root = objectMapper.readTree(rawResponse);
            JsonNode choice = root.path("choices").path(0);
            String finishReason = choice.path("finish_reason").asText("");
            if ("length".equals(finishReason)) {
                throw new DeepSeekLengthException();
            }

            String content = choice.path("message").path("content").asText("");
            if (content.isBlank()) {
                throw new DeepSeekException("DeepSeek 返回了空内容，请检查 prompt 是否明确要求 JSON 输出");
            }
            return content;
        } catch (DeepSeekException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new DeepSeekException("解析 DeepSeek 响应失败", ex);
        }
    }
}
