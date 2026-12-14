package com.evroute.iam.presentation.rest;

import com.evroute.iam.application.usecase.GetHealthUseCase;
import com.evroute.iam.presentation.rest.dto.response.HealthResponse;
import com.evroute.iam.presentation.rest.dto.response.ProblemDetailsResponse;
import com.evroute.iam.presentation.rest.mapper.IamReferenceRestMapper;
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
@Tag(name = "Operations", description = "Kiểm tra trạng thái hoạt động và kết nối cơ sở dữ liệu của IAM Service.")
public class HealthController {

    private final GetHealthUseCase getHealthUseCase;
    private final IamReferenceRestMapper mapper;

    @Operation(
            summary = "Kiểm tra trạng thái service",
            description = "Trả về `status: ok` khi `iam-service` và kết nối PostgreSQL (`evroute_iam`) đang sẵn sàng."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Service sẵn sàng nhận request."),
            @ApiResponse(
                    responseCode = "503",
                    description = "Cơ sở dữ liệu hoặc service tạm thời không khả dụng.",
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
