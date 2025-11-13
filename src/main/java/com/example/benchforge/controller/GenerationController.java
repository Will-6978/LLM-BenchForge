package com.example.benchforge.controller;

import com.example.benchforge.dto.GenerationRequest;
import com.example.benchforge.dto.QuestionDTO;
import com.example.benchforge.service.GenerationService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/generate")
@CrossOrigin(origins = "http://localhost:5173")
@Validated
public class GenerationController {

    private static final Logger log = LoggerFactory.getLogger(GenerationController.class);

    private final GenerationService generationService;

    public GenerationController(GenerationService generationService) {
        this.generationService = generationService;
    }

    @PostMapping("/text")
    public ResponseEntity<List<QuestionDTO>> generateFromText(
            @Valid @RequestBody GenerationRequest request) {
        try {
            List<QuestionDTO> questions = generationService.generate(request);
            return ResponseEntity.ok(questions);
        } catch (IllegalArgumentException e) {
            log.warn("生成题目参数异常: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("生成题目失败", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping(value = "/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<QuestionDTO>> generateFromFile(
            @RequestPart("file") MultipartFile file,
            @Valid @RequestPart("payload") GenerationRequest request) {
        try {
            List<QuestionDTO> questions = generationService.generateFromFile(file, request);
            return ResponseEntity.ok(questions);
        } catch (IllegalArgumentException e) {
            log.warn("RAG 生成参数异常: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("RAG 生成失败", e);
            return ResponseEntity.internalServerError().build();
        }
    }
}
