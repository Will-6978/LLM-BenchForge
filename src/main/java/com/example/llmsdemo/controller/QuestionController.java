// src/main/java/com/example/questiongenerator/controller/QuestionController.java

package com.example.llmsdemo.controller;

import com.example.llmsdemo.service.DeepSeekService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

@RestController // 注意：这里是 @RestController，不是 @Controller
@RequestMapping("/api")
@CrossOrigin(origins = "*") // 允许前端跨域访问（开发阶段）
public class QuestionController {

    @Autowired
    private DeepSeekService deepSeekService;

    @PostMapping("/generate")
    public Map<String, Object> generateQuestions(
            @RequestBody Map<String, Object> request) {

        String topic = request.get("topic").toString();
        String type = request.getOrDefault("type", "multiple_choice").toString();
        int num = Integer.parseInt(request.getOrDefault("num", "5").toString());

        String result = deepSeekService.generateQuestions(topic, type, num);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("result", result);
        response.put("topic", topic);

        return response;
    }

    @PostMapping("/importPdf")
    public Map<String, Object> importPdf(@RequestParam("file") MultipartFile file) {
        Map<String, Object> response = new HashMap<>();

        try {
            String extracted = deepSeekService.extractTextFromPdf(file);
            response.put("success", true);
            response.put("text", extracted);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getMessage());
        }

        return response;
    }

    @PostMapping("/export")
    public ResponseEntity<byte[]> exportFile(@RequestBody Map<String, Object> request) {
        String content = request.getOrDefault("content", "").toString();
        String filename = request.getOrDefault("filename", "export").toString();
        String format = request.getOrDefault("format", "txt").toString().toLowerCase();

        byte[] bytes = deepSeekService.exportContentToFileBytes(filename, content, format);

        String ext = switch (format) {
            case "pdf" -> "pdf";
            case "json" -> "json";
            default -> "txt";
        };

        MediaType mediaType = switch (ext) {
            case "pdf" -> MediaType.APPLICATION_PDF;
            case "json" -> MediaType.APPLICATION_JSON;
            default -> MediaType.TEXT_PLAIN;
        };

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(mediaType);
        headers.setContentLength(bytes.length);
        headers.setContentDispositionFormData("attachment", filename + "." + ext);

        return ResponseEntity.ok().headers(headers).body(bytes);
    }
}
