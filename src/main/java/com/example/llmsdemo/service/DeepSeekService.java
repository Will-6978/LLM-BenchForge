package com.example.llmsdemo.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DeepSeekService {

    @Value("${deepseek.api.key}")
    private String apiKey;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public String generateQuestions(String topic, String type, int num) {
        // 使用正确的DeepSeek API端点
        String url = "https://api.deepseek.com/v1/chat/completions";

        // 构建请求体 - 按照DeepSeek API规范
        Map<String, Object> request = new HashMap<>();
        request.put("model", "deepseek-chat");
        request.put("temperature", 0.7);
        request.put("max_tokens", 2048);
        request.put("stream", false);

        String typeName = switch (type) {
            case "true_false" -> "判断题";
            case "fill_in_blank" -> "填空题";
            default -> "选择题";
        };

        String prompt = String.format(
                "请围绕主题【%s】生成 %d 道 %s。要求内容准确、格式清晰，适合教学使用。",
                topic, num, typeName
        );

        // 构建messages数组
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", "你是一个专业的教育内容生成助手。"));
        messages.add(Map.of("role", "user", "content", prompt));
        request.put("messages", messages);

        // 设置 Header
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + apiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);

        try {
            System.out.println("发送请求到DeepSeek API: " + url);
            ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);
            
            System.out.println("API响应状态码: " + response.getStatusCodeValue());
            System.out.println("API响应体: " + response.getBody());
            
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                JsonNode root = objectMapper.readTree(response.getBody());
                if (root.has("choices") && !root.path("choices").isEmpty()) {
                    return root.path("choices").get(0).path("message").path("content").asText("调用失败：未返回内容");
                } else {
                    return "调用失败：API返回空的choices数组";
                }
            } else {
                return "调用失败：HTTP状态码 " + response.getStatusCodeValue() + "，响应体: " + response.getBody();
            }
        } catch (Exception e) {
            System.err.println("DeepSeek API调用异常: " + e.getMessage());
            e.printStackTrace();
            return "调用失败：" + e.getMessage();
        }
    }
}
