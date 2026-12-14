package com.evroute.iam.presentation.rest;

import com.evroute.iam.application.dto.SaveFavoriteStationCommand;
import com.evroute.iam.application.usecase.ListMyFavoriteStationsUseCase;
import com.evroute.iam.application.usecase.RemoveFavoriteStationUseCase;
import com.evroute.iam.application.usecase.SaveFavoriteStationUseCase;
import com.evroute.iam.domain.model.entity.FavoriteStation;
import com.evroute.iam.domain.model.valueobject.AuthenticatedActor;
import com.evroute.iam.presentation.rest.dto.request.SaveFavoriteStationRequest;
import com.evroute.iam.presentation.rest.dto.response.FavoriteStationResponse;
import com.evroute.iam.presentation.rest.mapper.PersonalResourcesRestMapper;
import com.evroute.iam.presentation.rest.mapper.RequestActorResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users/me/favorites")
@RequiredArgsConstructor
@SecurityRequirement(name = "BearerAuth")
@Tag(name = "User Profile", description = "Quản lý danh sách trạm sạc yêu thích của người dùng.")
public class UserFavoriteStationController {

    private final ListMyFavoriteStationsUseCase listMyFavoriteStationsUseCase;
    private final SaveFavoriteStationUseCase saveFavoriteStationUseCase;
    private final RemoveFavoriteStationUseCase removeFavoriteStationUseCase;
    private final RequestActorResolver actorResolver;
    private final PersonalResourcesRestMapper mapper;

    @Operation(summary = "Danh sách trạm sạc yêu thích")
    @GetMapping
    public List<FavoriteStationResponse> listMyFavorites(HttpServletRequest httpRequest) {
        AuthenticatedActor actor = actorResolver.requireAuthenticated(httpRequest);

        return mapper.toFavoriteResponses(listMyFavoriteStationsUseCase.execute(actor.userId()));
    }

    @Operation(summary = "Lưu hoặc cập nhật ghi chú trạm yêu thích")
    @PutMapping("/{stationId}")
    public FavoriteStationResponse saveFavoriteStation(
            @PathVariable UUID stationId,
            @Valid @RequestBody(required = false) SaveFavoriteStationRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthenticatedActor actor = actorResolver.requireAuthenticated(httpRequest);
        String note = request != null ? request.note() : null;
        FavoriteStation saved = saveFavoriteStationUseCase.execute(
                new SaveFavoriteStationCommand(actor.userId(), stationId, note)
        );

        return mapper.toFavoriteResponse(saved);
    }

    @Operation(summary = "Bỏ lưu trạm sạc yêu thích")
    @ApiResponse(responseCode = "204", description = "Đã bỏ lưu trạm yêu thích.")
    @DeleteMapping("/{stationId}")
    public ResponseEntity<Void> removeFavoriteStation(
            @PathVariable UUID stationId,
            HttpServletRequest httpRequest
    ) {
        AuthenticatedActor actor = actorResolver.requireAuthenticated(httpRequest);
        removeFavoriteStationUseCase.execute(actor.userId(), stationId);

        return ResponseEntity.noContent().build();
    }
}
