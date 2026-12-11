package com.evroute.charging.presentation.rest;

import com.evroute.charging.application.usecase.GetHealthUseCase;
import com.evroute.charging.presentation.rest.dto.response.HealthResponse;
import com.evroute.charging.presentation.rest.dto.response.ProblemDetailsResponse;
import com.evroute.charging.presentation.rest.mapper.ReferenceDataRestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Tag(name = "Operations", description = "Kiểm tra trạng thái hoạt động của service và kết nối cơ sở dữ liệu.")
public class HealthController {

    private final GetHealthUseCase getHealthUseCase;
    private final ReferenceDataRestMapper mapper;

    @Operation(
            summary = "Kiểm tra trạng thái service",
            description = "Trả về `status: ok` khi ứng dụng và kết nối PostgreSQL đang sẵn sàng."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Service đang hoạt động bình thường."),
            @ApiResponse(
                    responseCode = "503",
                    description = "Cơ sở dữ liệu hoặc service tạm thời không sẵn sàng.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @GetMapping({"/api/v1/health", "/health"})
    public HealthResponse getHealth() {
        return mapper.toHealthResponse(getHealthUseCase.execute());
    }
}
