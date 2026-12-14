package com.evroute.iam.application.usecase;

import com.evroute.iam.domain.model.entity.FavoriteStation;

import java.util.List;
import java.util.UUID;

public interface ListMyFavoriteStationsUseCase {

    List<FavoriteStation> execute(UUID userId);
}
