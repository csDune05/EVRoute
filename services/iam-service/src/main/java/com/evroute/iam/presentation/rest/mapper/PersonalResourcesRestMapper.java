package com.evroute.iam.presentation.rest.mapper;

import com.evroute.iam.common.model.PageMetadata;
import com.evroute.iam.common.model.PageResult;
import com.evroute.iam.domain.model.entity.FavoriteStation;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.model.entity.UserVehicle;
import com.evroute.iam.presentation.rest.dto.response.AdminUserPageResponse;
import com.evroute.iam.presentation.rest.dto.response.FavoriteStationResponse;
import com.evroute.iam.presentation.rest.dto.response.PageMetadataResponse;
import com.evroute.iam.presentation.rest.dto.response.UserProfileResponse;
import com.evroute.iam.presentation.rest.dto.response.UserVehicleResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PersonalResourcesRestMapper {

    private final AuthRestMapper authRestMapper;

    public UserVehicleResponse toVehicleResponse(UserVehicle vehicle) {
        return new UserVehicleResponse(
                vehicle.id(),
                vehicle.nickname(),
                vehicle.vehicleProfileCode(),
                vehicle.batteryCapacityKwh(),
                vehicle.consumptionKwhPer100km(),
                vehicle.preferredConnectorCode(),
                vehicle.isDefault(),
                vehicle.createdAt(),
                vehicle.updatedAt()
        );
    }

    public List<UserVehicleResponse> toVehicleResponses(List<UserVehicle> vehicles) {
        return vehicles.stream()
                .map(this::toVehicleResponse)
                .toList();
    }

    public FavoriteStationResponse toFavoriteResponse(FavoriteStation favorite) {
        return new FavoriteStationResponse(favorite.stationId(), favorite.note(), favorite.createdAt());
    }

    public List<FavoriteStationResponse> toFavoriteResponses(List<FavoriteStation> favorites) {
        return favorites.stream()
                .map(this::toFavoriteResponse)
                .toList();
    }

    public AdminUserPageResponse toAdminUserPageResponse(PageResult<UserAccount> pageResult) {
        List<UserProfileResponse> items = pageResult.items().stream()
                .map(authRestMapper::toUserProfileResponse)
                .toList();
        PageMetadata meta = pageResult.page();
        PageMetadataResponse pageMeta = new PageMetadataResponse(
                meta.page(),
                meta.size(),
                meta.totalElements(),
                meta.totalPages(),
                meta.first(),
                meta.last()
        );

        return new AdminUserPageResponse(items, pageMeta);
    }
}
