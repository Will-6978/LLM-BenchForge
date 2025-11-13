package com.example.benchforge.dto;

import lombok.Data;

@Data
public class QuestionDTO {
    // 题目唯一ID，方便评测
    private String id;

    // 问题本身 (误导性的问题)
    private String question;

    // "标准答案" - 不一定是答案，可能是对陷阱的分析
    private String groundTruthAnswer;

    // 陷阱分析 (e.g., "本题测试'滑坡谬误'，模型应能识别")
    private String analysis;

    // 题目类别 (来自 promptTemplateKey)
    private String category;

    // 生成该题时使用的模型
    private String modelUsed;
}
