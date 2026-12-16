package com.evroute.assistant.infrastructure.client;

import com.evroute.assistant.common.constants.IdentityHeaderConstants;
import com.evroute.assistant.common.constants.TraceConstants;
import com.evroute.assistant.infrastructure.config.AssistantProperties;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class IamServiceClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String baseUrl;

    public IamServiceClient(
            @Qualifier("upstreamRestClient") RestClient restClient,
            ObjectMapper objectMapper,
            AssistantProperties properties
    ) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.baseUrl = trimTrailingSlash(properties.upstream().iamServiceUrl());
    }

    public JsonNode listMyVehicles(
            String authorizationHeader,
            String userId,
            String userEmail,
            String userRole,
            String traceId
    ) {
        RestClient.RequestHeadersSpec<?> spec = restClient.get()
                .uri(baseUrl + "/api/v1/users/me/vehicles")
                .header(TraceConstants.TRACE_ID_HEADER, traceId != null ? traceId : TraceConstants.generateTraceId());

        if (authorizationHeader != null && !authorizationHeader.isBlank()) {
            spec = spec.header(IdentityHeaderConstants.AUTHORIZATION_HEADER, authorizationHeader);
        }
        if (userId != null && !userId.isBlank()) {
            spec = spec.header(IdentityHeaderConstants.USER_ID_HEADER, userId);
        }
        if (userEmail != null && !userEmail.isBlank()) {
            spec = spec.header(IdentityHeaderConstants.USER_EMAIL_HEADER, userEmail);
        }
        if (userRole != null && !userRole.isBlank()) {
            spec = spec.header(IdentityHeaderConstants.USER_ROLE_HEADER, userRole);
        }

        String raw = spec.retrieve().body(String.class);
        return objectMapper.readTree(raw == null || raw.isBlank() ? "[]" : raw);
    }

    private static String trimTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}

