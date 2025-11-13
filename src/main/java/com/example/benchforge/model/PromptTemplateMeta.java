package com.example.benchforge.model;

import java.util.List;

public record PromptTemplateMeta(
        String key,
        String trapType,
        String questionFormat,
        String displayName,
        String description,
        List<PromptParameter> parameters,
        String promptFile,
        OutputSchema outputSchema) {

    public record OutputSchema(
            List<String> requiredFields,
            String guidance) {
    }
}
