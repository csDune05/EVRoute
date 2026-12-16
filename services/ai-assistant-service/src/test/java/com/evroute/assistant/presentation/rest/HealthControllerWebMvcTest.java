package com.evroute.assistant.presentation.rest;

import com.evroute.assistant.application.usecase.GetHealthUseCase;
import com.evroute.assistant.common.constants.TraceConstants;
import com.evroute.assistant.common.error.CommonErrorCode;
import com.evroute.assistant.common.error.DomainException;
import com.evroute.assistant.domain.enums.LlmProviderType;
import com.evroute.assistant.domain.model.HealthStatus;
import com.evroute.assistant.infrastructure.config.TraceIdFilter;
import com.evroute.assistant.presentation.rest.mapper.AssistantRestMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = HealthController.class)
@Import({AssistantRestMapper.class, GlobalExceptionHandler.class, TraceIdFilter.class})
class HealthControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetHealthUseCase getHealthUseCase;

    @Test
    void getHealth_shouldReturn200WithConfiguredProvidersOnApiV1AndRootAlias() throws Exception {
        Instant timestamp = Instant.parse("2026-12-16T08:30:00Z");
        when(getHealthUseCase.execute()).thenReturn(
                new HealthStatus(
                        "ok",
                        "ai-assistant-service",
                        List.of(LlmProviderType.GEMINI, LlmProviderType.GROQ),
                        timestamp
                )
        );

        mockMvc.perform(get("/api/v1/health").header(TraceConstants.TRACE_ID_HEADER, "trace-ai-001"))
                .andExpect(status().isOk())
                .andExpect(header().string(TraceConstants.TRACE_ID_HEADER, "trace-ai-001"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.service").value("ai-assistant-service"))
                .andExpect(jsonPath("$.configuredProviders[0]").value("GEMINI"))
                .andExpect(jsonPath("$.configuredProviders[1]").value("GROQ"))
                .andExpect(jsonPath("$.timestamp").value("2026-12-16T08:30:00Z"));

        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(header().exists(TraceConstants.TRACE_ID_HEADER))
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void getHealth_shouldReturn503ProblemDetailsWhenDatabaseUnavailable() throws Exception {
        when(getHealthUseCase.execute()).thenThrow(
                new DomainException(CommonErrorCode.SERVICE_UNAVAILABLE, "Assistant DB unavailable")
        );

        mockMvc.perform(get("/api/v1/health").header(TraceConstants.TRACE_ID_HEADER, "trace-ai-503"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"))
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.traceId").value("trace-ai-503"));
    }
}
