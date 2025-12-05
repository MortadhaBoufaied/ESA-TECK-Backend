package com.esa.tech.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class OllamaConfig {

    @Value("${ollama.url:http://ollama:11434}")
    private String ollamaBaseUrl;

    @Value("${ollama.model:llama3.2}")
    private String defaultModel;

    @Value("${ollama.timeout:120000}")
    private int timeout;

    @Bean
    public WebClient ollamaWebClient() {
        return WebClient.builder()
                .baseUrl(ollamaBaseUrl)
                .build();
    }

    public String getDefaultModel() {
        return defaultModel;
    }

    public int getTimeout() {
        return timeout;
    }
}