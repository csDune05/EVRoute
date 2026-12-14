package com.evroute.iam.presentation.rest;

import com.evroute.iam.application.dto.UpsertUserVehicleCommand;
import com.evroute.iam.application.usecase.CreateMyVehicleUseCase;
import com.evroute.iam.application.usecase.DeleteMyVehicleUseCase;
import com.evroute.iam.application.usecase.ListMyVehiclesUseCase;
import com.evroute.iam.application.usecase.UpdateMyVehicleUseCase;
import com.evroute.iam.domain.model.entity.UserVehicle;
import com.evroute.iam.domain.model.valueobject.AuthenticatedActor;
import com.evroute.iam.presentation.rest.dto.request.UpsertUserVehicleRequest;
import com.evroute.iam.presentation.rest.dto.response.ProblemDetailsResponse;
import com.evroute.iam.presentation.rest.dto.response.UserVehicleResponse;
import com.evroute.iam.presentation.rest.mapper.PersonalResourcesRestMapper;
import com.evroute.iam.presentation.rest.mapper.RequestActorResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users/me/vehicles")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "User Profile", description = "Quản lý hồ sơ xe điện cá nhân phục vụ chọn nhanh trên Trip Planner.")
public class UserVehicleController {

    private final ListMyVehiclesUseCase listMyVehiclesUseCase;
    private final CreateMyVehicleUseCase createMyVehicleUseCase;
    private final UpdateMyVehicleUseCase updateMyVehicleUseCase;
    private final DeleteMyVehicleUseCase deleteMyVehicleUseCase;
    private final RequestActorResolver actorResolver;
    private final PersonalResourcesRestMapper mapper;

    @Operation(summary = "Danh sách xe EV cá nhân")
    @GetMapping
    public List<UserVehicleResponse> listMyVehicles(HttpServletRequest httpRequest) {
        AuthenticatedActor actor = actorResolver.requireAuthenticated(httpRequest);

        return mapper.toVehicleResponses(listMyVehiclesUseCase.execute(actor.userId()));
    }

    @Operation(summary = "Thêm xe EV cá nhân")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Đã tạo hồ sơ xe."),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dữ liệu không hợp lệ.",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsResponse.class))
            )
    })
    @PostMapping
    public ResponseEntity<UserVehicleResponse> createMyVehicle(
            @Valid @RequestBody UpsertUserVehicleRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthenticatedActor actor = actorResolver.requireAuthenticated(httpRequest);
        UserVehicle created = createMyVehicleUseCase.execute(new UpsertUserVehicleCommand(
                actor.userId(),
                null,
                request.nickname(),
                request.vehicleProfileCode(),
                request.batteryCapacityKwh(),
                request.consumptionKwhPer100km(),
                request.preferredConnectorCode(),
                Boolean.TRUE.equals(request.isDefault())
        ));

        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toVehicleResponse(created));
    }

    @Operation(summary = "Cập nhật xe EV cá nhân")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Đã cập nhật hồ sơ xe."),
            @ApiResponse(
                    responseCode = "404",
                    description = "Không tìm thấy xe thuộc tài khoản hiện tại.",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsResponse.class))
            )
    })
    @PutMapping("/{vehicleId}")
    public UserVehicleResponse updateMyVehicle(
            @PathVariable UUID vehicleId,
            @Valid @RequestBody UpsertUserVehicleRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthenticatedActor actor = actorResolver.requireAuthenticated(httpRequest);
        UserVehicle updated = updateMyVehicleUseCase.execute(new UpsertUserVehicleCommand(
                actor.userId(),
                vehicleId,
                request.nickname(),
                request.vehicleProfileCode(),
                request.batteryCapacityKwh(),
                request.consumptionKwhPer100km(),
                request.preferredConnectorCode(),
                Boolean.TRUE.equals(request.isDefault())
        ));

        return mapper.toVehicleResponse(updated);
    }

    @Operation(summary = "Xóa xe EV cá nhân")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Đã xóa hồ sơ xe."),
            @ApiResponse(
                    responseCode = "404",
                    description = "Không tìm thấy xe thuộc tài khoản hiện tại.",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetailsResponse.class))
            )
    })
    @DeleteMapping("/{vehicleId}")
    public ResponseEntity<Void> deleteMyVehicle(
            @PathVariable UUID vehicleId,
            HttpServletRequest httpRequest
    ) {
        AuthenticatedActor actor = actorResolver.requireAuthenticated(httpRequest);
        deleteMyVehicleUseCase.execute(actor.userId(), vehicleId);

        return ResponseEntity.noContent().build();
    }
}
