package com.evroute.routing.presentation.rest;

import com.evroute.routing.application.usecase.ListVehicleProfilesUseCase;
import com.evroute.routing.presentation.rest.dto.response.ProblemDetailsResponse;
import com.evroute.routing.presentation.rest.dto.response.VehicleProfileResponse;
import com.evroute.routing.presentation.rest.mapper.RoutingReferenceRestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/vehicle-profiles")
@RequiredArgsConstructor
@Tag(name = "Vehicle Profiles", description = "Danh mục hồ sơ phương tiện được hỗ trợ trên đồ thị mạng đường.")
public class VehicleProfileController {

    private final ListVehicleProfilesUseCase listVehicleProfilesUseCase;
    private final RoutingReferenceRestMapper mapper;

    @Operation(
            summary = "Lấy danh sách hồ sơ phương tiện định tuyến",
            description = "Trả về các hồ sơ phương tiện đang hoạt động trong `routing.vehicle_profile` (`CAR`, `MOTORCYCLE`)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Danh sách hồ sơ phương tiện đang hoạt động."),
            @ApiResponse(
                    responseCode = "500",
                    description = "Lỗi hệ thống ngoài dự kiến.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @GetMapping
    public List<VehicleProfileResponse> listVehicleProfiles() {
        return mapper.toVehicleProfileResponses(listVehicleProfilesUseCase.execute());
    }
}
