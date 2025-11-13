package com.example.benchforge.model;

import java.util.List;

public record PromptTemplateMeta(
        String key,
        String displayName,
        String description,
        List<PromptParameter> parameters,
        String promptFile) {
}
