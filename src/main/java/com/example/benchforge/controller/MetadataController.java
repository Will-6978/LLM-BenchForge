package com.example.benchforge.controller;

import com.example.benchforge.model.PromptTemplateMeta;
import com.example.benchforge.service.PromptService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/meta")
@CrossOrigin(origins = "http://localhost:5173")
public class MetadataController {

    private final PromptService promptService;

    public MetadataController(PromptService promptService) {
        this.promptService = promptService;
    }

    @GetMapping("/templates")
    public ResponseEntity<List<PromptTemplateMeta>> listTemplates() {
        return ResponseEntity.ok(promptService.listTemplateMeta());
    }

    @GetMapping("/templates/{key}")
    public ResponseEntity<PromptTemplateMeta> getTemplate(@PathVariable String key) {
        PromptTemplateMeta meta = promptService.getTemplateMeta(key);
        if (meta == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(meta);
    }

    @GetMapping("/matrix")
    public ResponseEntity<Map<String, Map<String, PromptTemplateMeta>>> getTemplateMatrix() {
        return ResponseEntity.ok(promptService.listTemplateMatrix());
    }
}
