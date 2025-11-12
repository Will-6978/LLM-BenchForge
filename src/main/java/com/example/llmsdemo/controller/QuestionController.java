// src/main/java/com/example/questiongenerator/controller/QuestionController.java

package com.example.llmsdemo.controller;

import com.example.llmsdemo.service.DeepSeekService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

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
}
