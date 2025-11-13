package com.example.benchforge.model;

public record PromptParameter(
        String name,
        String label,
        boolean required,
        String placeholder,
        String defaultValue) {
}
