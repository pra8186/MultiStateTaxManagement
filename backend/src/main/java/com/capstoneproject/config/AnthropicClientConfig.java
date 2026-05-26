package com.capstoneproject.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class AnthropicClientConfig {

    private static final String ANTHROPIC_BASE_URL = "https://api.anthropic.com";
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    @Bean(name = "anthropicRestClient")
    public RestClient anthropicRestClient(AnthropicProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(10_000);
        requestFactory.setReadTimeout(60_000);

        return RestClient.builder()
                .baseUrl(ANTHROPIC_BASE_URL)
                .requestFactory(requestFactory)
                .defaultHeader("anthropic-version", ANTHROPIC_VERSION)
                .defaultHeader("content-type", "application/json")
                .requestInterceptor((request, body, execution) -> {
                    if (properties.apiKey() != null && !properties.apiKey().isBlank()) {
                        request.getHeaders().set("x-api-key", properties.apiKey());
                    }
                    return execution.execute(request, body);
                })
                .build();
    }
}
