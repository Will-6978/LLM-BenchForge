package com.example.benchforge.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class LLMService {

    private static final Logger log = LoggerFactory.getLogger(LLMService.class);
    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(60);

    private final WebClient deepseekWebClient;

    @Autowired
    public LLMService(@Qualifier("deepseekWebClient") WebClient deepseekWebClient) {
        this.deepseekWebClient = deepseekWebClient;
    }

    /**
     * 调用LLM API并获取原始JSON字符串响应
     *
     * @param model       使用的模型
     * @param finalPrompt 填充好的提示词
     * @return LLM返回的JSON字符串 (e.g., "[{...}, {...}]")
     */
    public String getCompletion(String model, String finalPrompt) {
        try {
            Map<String, Object> body = buildRequestBody(model, finalPrompt);

            return deepseekWebClient.post()
                    .uri("/chat/completions")
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(DEFAULT_TIMEOUT)
                    .block();
        } catch (WebClientResponseException e) {
            log.error("LLM 接口返回错误状态码: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new IllegalStateException("LLM 请求失败: " + e.getStatusCode(), e);
        } catch (WebClientRequestException e) {
            log.error("LLM 请求无法到达服务端: {}", e.getMessage());
            throw new IllegalStateException("无法连接到 LLM 服务: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("调用 LLM 发生未知错误: {}", e.getMessage());
            throw new IllegalStateException("调用 LLM 出现异常", e);
        }
    }

    private Map<String, Object> buildRequestBody(String model, String finalPrompt) {
        Map<String, Object> body = new HashMap<>();
        body.put("model", model);
        Map<String, String> message = Map.of("role", "user", "content", finalPrompt);
        body.put("messages", List.of(message));
        body.put("temperature", 0.7);
        body.put("top_p", 0.95);
        return body;
    }
}
