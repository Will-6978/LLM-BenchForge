package com.example.benchforge.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class QuestionDTO {
    // 题目唯一ID，方便评测
    private String id;

    // 问题本身 (误导性的问题)
    private String question;

    // "标准答案" - 不一定是答案，可能是对陷阱的分析
    private String groundTruthAnswer;

    // 陷阱分析 (e.g., "本题测试'滑坡谬误'，模型应能识别")
    private String analysis;

    // 题目类别 (来自 promptTemplateKey 或 trapType)
    private String category;

    // 题目格式 (open-ended, multiple-choice 等)
    private String format;

    // 选择题选项
    private List<String> options;

    // 正确答案在 options 中的索引
    private Integer correctOptionIndex;

    // 其他结构化字段
    private Map<String, Object> extra;

    // 生成该题时使用的模型
    private String modelUsed;
}
