package com.evroute.iam.presentation.rest;

import com.evroute.iam.application.dto.HealthStatusResult;
import com.evroute.iam.application.usecase.GetHealthUseCase;
import com.evroute.iam.common.constants.TraceConstants;
import com.evroute.iam.common.error.CommonErrorCode;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.infrastructure.config.TraceIdFilter;
import com.evroute.iam.presentation.rest.mapper.IamReferenceRestMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = HealthController.class)
@Import({IamReferenceRestMapper.class, GlobalExceptionHandler.class, TraceIdFilter.class})
class HealthControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetHealthUseCase getHealthUseCase;

    @Test
    void getHealth_shouldReturn200WithOpenApiFieldsOnBothApiV1AndRootAlias() throws Exception {
        Instant timestamp = Instant.parse("2026-12-14T10:30:00Z");
        when(getHealthUseCase.execute()).thenReturn(
                new HealthStatusResult("ok", "iam-service", timestamp)
        );

        mockMvc.perform(get("/api/v1/health").header(TraceConstants.TRACE_ID_HEADER, "trace-iam-001"))
                .andExpect(status().isOk())
                .andExpect(header().string(TraceConstants.TRACE_ID_HEADER, "trace-iam-001"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.service").value("iam-service"))
                .andExpect(jsonPath("$.timestamp").value("2026-12-14T10:30:00Z"));

        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(header().exists(TraceConstants.TRACE_ID_HEADER))
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void getHealth_shouldReturn503ProblemDetailsWhenDatabaseUnavailable() throws Exception {
        when(getHealthUseCase.execute()).thenThrow(
                new DomainException(CommonErrorCode.SERVICE_UNAVAILABLE, "IAM DB unavailable")
        );

        mockMvc.perform(get("/api/v1/health").header(TraceConstants.TRACE_ID_HEADER, "trace-iam-503"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"))
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.traceId").value("trace-iam-503"));
    }
}
