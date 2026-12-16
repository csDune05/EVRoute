package com.evroute.assistant.domain.model;

public record ToolExecutionContext(
        ClientMapContext clientContext,
        AuthenticatedUser authenticatedUser,
        String traceId
) {

    public boolean isAuthenticated() {
        return authenticatedUser != null && authenticatedUser.userId() != null;
    }
}

