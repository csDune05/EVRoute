package com.evroute.charging.presentation.rest;

import com.evroute.charging.common.constants.TraceConstants;
import com.evroute.charging.common.error.CommonErrorCode;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.error.FieldViolation;
import com.evroute.charging.domain.enums.StationStatisticDimension;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.infrastructure.config.TraceIdFilter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = GlobalExceptionHandlerWebMvcTest.ErrorProbeController.class)
@Import({
        GlobalExceptionHandlerWebMvcTest.ErrorProbeController.class,
        GlobalExceptionHandler.class,
        TraceIdFilter.class
})
class GlobalExceptionHandlerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void handleDomainException_shouldReturn400ProblemDetailsWithViolationsAndPropagatedTraceId() throws Exception {
        mockMvc.perform(get("/api/v1/test-errors/multi-field")
                        .header(TraceConstants.TRACE_ID_HEADER, "trace-test-123456"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(header().string(TraceConstants.TRACE_ID_HEADER, "trace-test-123456"))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.traceId").value("trace-test-123456"))
                .andExpect(jsonPath("$.instance").value("/api/v1/test-errors/multi-field"))
                .andExpect(jsonPath("$.errors.length()").value(2))
                .andExpect(jsonPath("$.errors[0].field").value("minPowerKw"))
                .andExpect(jsonPath("$.errors[1].field").value("priceType"));
    }

    @Test
    void handleDomainException_shouldReturn404WithoutErrorsArray_whenStationNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/test-errors/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("STATION_NOT_FOUND"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.traceId").isNotEmpty())
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test
    void handleDomainException_shouldReturn503_whenServiceUnavailable() throws Exception {
        mockMvc.perform(get("/api/v1/test-errors/unavailable"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"))
                .andExpect(jsonPath("$.status").value(503));
    }

    @Test
    void handleTypeMismatch_shouldReturnHelpful400ForInvalidUuidAndEnum() throws Exception {
        mockMvc.perform(get("/api/v1/test-errors/uuid/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors[0].field").value("stationId"))
                .andExpect(jsonPath("$.errors[0].message").value(containsString("UUID")));

        mockMvc.perform(get("/api/v1/test-errors/enum").param("groupBy", "INVALID_DIM"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors[0].field").value("groupBy"))
                .andExpect(jsonPath("$.errors[0].message").value(containsString("OPERATOR")));
    }

    @Test
    void handleMissingParameter_shouldReturn400NamingMissingParam() throws Exception {
        mockMvc.perform(get("/api/v1/test-errors/enum"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors[0].field").value("groupBy"));
    }

    @Test
    void handleUnexpectedException_shouldReturn500AndHideInternalErrorDetails() throws Exception {
        mockMvc.perform(get("/api/v1/test-errors/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.detail").value("Server gặp lỗi ngoài dự kiến."))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @RestController
    @RequestMapping("/api/v1/test-errors")
    static class ErrorProbeController {

        @GetMapping("/multi-field")
        String multiField() {
            throw DomainException.invalidFields(List.of(
                    new FieldViolation("minPowerKw", "phải nhỏ hơn hoặc bằng maxPowerKw"),
                    new FieldViolation("priceType", "bắt buộc gửi kèm priceType")
            ));
        }

        @GetMapping("/not-found")
        String notFound() {
            throw new DomainException(ChargingErrorCode.STATION_NOT_FOUND);
        }

        @GetMapping("/unavailable")
        String unavailable() {
            throw new DomainException(CommonErrorCode.SERVICE_UNAVAILABLE);
        }

        @GetMapping("/uuid/{stationId}")
        String uuid(@PathVariable UUID stationId) {
            return stationId.toString();
        }

        @GetMapping("/enum")
        String enumParam(@RequestParam StationStatisticDimension groupBy) {
            return groupBy.name();
        }

        @GetMapping("/boom")
        String boom() {
            throw new IllegalStateException("sensitive database password detail");
        }
    }
}
