package com.evroute.assistant.infrastructure.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class RestClientConfig {

    public static final String LLM_REST_CLIENT = "llmRestClient";
    public static final String UPSTREAM_REST_CLIENT = "upstreamRestClient";

    @Bean
    @Qualifier(LLM_REST_CLIENT)
    public RestClient llmRestClient(AssistantProperties properties) {
        return RestClient.builder()
                .requestFactory(buildRequestFactory(
                        properties.llm().connectTimeout(),
                        properties.llm().readTimeout()
                ))
                .build();
    }

    @Bean
    @Qualifier(UPSTREAM_REST_CLIENT)
    public RestClient upstreamRestClient(AssistantProperties properties) {
        return RestClient.builder()
                .requestFactory(buildRequestFactory(
                        properties.upstream().connectTimeout(),
                        properties.upstream().readTimeout()
                ))
                .build();
    }

    private static SimpleClientHttpRequestFactory buildRequestFactory(
            Duration connectTimeout,
            Duration readTimeout
    ) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) connectTimeout.toMillis());
        factory.setReadTimeout((int) readTimeout.toMillis());

        return factory;
    }
}
