package com.example.llmsdemo.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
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

    /**
     * 从上传的 PDF 文件中提取文本内容（简单实现，适用于文本型 PDF）。
     */
    public String extractTextFromPdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return "";
        }

        try (InputStream in = file.getInputStream(); PDDocument document = PDDocument.load(in)) {
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);
            return text == null ? "" : text.trim();
        } catch (Exception e) {
            e.printStackTrace();
            return "ERROR: 无法解析PDF: " + e.getMessage();
        }
    }

    /**
     * 导出内容到指定格式的字节数组（支持 txt, json, pdf）。
     * 返回的字节数组可直接用于 ResponseEntity<byte[]> 作为附件下载。
     */
    public byte[] exportContentToFileBytes(String filename, String content, String format) {
        if (format == null) format = "txt";
        format = format.toLowerCase();

        try {
            if ("json".equals(format)) {
                // 简单把 content 当做 JSON 字符串输出
                return content.getBytes(StandardCharsets.UTF_8);
            } else if ("pdf".equals(format)) {
                try (PDDocument doc = new PDDocument(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                    PDPage page = new PDPage();
                    doc.addPage(page);

                    PDPageContentStream cs = new PDPageContentStream(doc, page);
                    cs.beginText();
                    cs.setFont(PDType1Font.HELVETICA, 12);
                    cs.setLeading(14.5f);
                    cs.newLineAtOffset(50, 750);

                    String[] lines = content.split("\r?\n");
                    for (String line : lines) {
                        // 如果太长可适当断行（非常简单的断行）
                        int max = 90;
                        String s = line;
                        while (s.length() > max) {
                            cs.showText(s.substring(0, max));
                            cs.newLine();
                            s = s.substring(max);
                        }
                        cs.showText(s);
                        cs.newLine();
                    }

                    cs.endText();
                    cs.close();

                    doc.save(baos);
                    return baos.toByteArray();
                }
            } else {
                // 默认 txt
                return content.getBytes(StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            e.printStackTrace();
            return ("ERROR: 导出失败: " + e.getMessage()).getBytes(StandardCharsets.UTF_8);
        }
    }
}
