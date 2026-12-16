package com.evroute.assistant.presentation.rest.mapper;

import com.evroute.assistant.domain.model.HealthStatus;
import com.evroute.assistant.presentation.rest.dto.response.HealthResponse;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AssistantRestMapper {

    public HealthResponse toHealthResponse(HealthStatus status) {
        List<String> providers = status.configuredProviders().stream()
                .map(Enum::name)
                .toList();

        return new HealthResponse(
                status.status(),
                status.service(),
                providers,
                status.timestamp()
        );
    }
}
