package com.example.benchforge.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Value("${deepseek.api.baseurl:http://localhost:8080}")
    private String deepseekBaseUrl;

    @Value("${deepseek.api.key:}")
    private String deepseekApiKey;

    @Bean(name = "deepseekWebClient")
    public WebClient deepseekWebClient() {
        WebClient.Builder b = WebClient.builder().baseUrl(deepseekBaseUrl)
                .defaultHeader("Content-Type", "application/json");
        if (deepseekApiKey != null && !deepseekApiKey.isBlank()) {
            b.defaultHeader("Authorization", "Bearer " + deepseekApiKey);
        }
        return b.build();
    }
}
