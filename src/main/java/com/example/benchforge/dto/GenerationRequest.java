package com.example.benchforge.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.Map;

@Data
public class GenerationRequest {
    // 目标 LLM (e.g., "deepseek-v2")
    @NotBlank(message = "model 不能为空")
    private String model;

    // 核心：要使用的提示词模板的Key
    // e.g., "LOGIC_TRAP", "FACTUAL_TRAP", "RAG_PROBE"
    @NotBlank(message = "promptTemplateKey 不能为空")
    private String promptTemplateKey;

    // 需要生成的题目数量
    @Min(value = 1, message = "count 至少为 1")
    private int count;

    // 注入到提示词模板中的动态参数
    // e.g., {"topic": "美国历史", "difficulty": "高"}
    private Map<String, String> parameters;

    // (可选, 用于 RAG) 上下文内容
    @Size(max = 16000, message = "context 长度不能超过 16000 字符")
    private String context;
}
