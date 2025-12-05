package com.esa.tech.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class MayanConfig {

    @Value("${mayan.edms.url:http://localhost:8000}")
    private String mayanBaseUrl;

    @Value("${mayan.edms.username:admin}")
    private String mayanUsername;

    @Value("${mayan.edms.password:admin}")
    private String mayanPassword;

    @Bean
    public WebClient mayanWebClient() {
        return WebClient.builder()
                .baseUrl(mayanBaseUrl)
                .defaultHeaders(headers -> {
                    String auth = mayanUsername + ":" + mayanPassword;
                    String encodedAuth = java.util.Base64.getEncoder()
                            .encodeToString(auth.getBytes());
                    headers.set("Authorization", "Basic " + encodedAuth);
                })
                .build();
    }
}