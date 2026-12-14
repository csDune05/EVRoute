package com.evroute.iam.application.usecase;

import com.evroute.iam.application.dto.SaveFavoriteStationCommand;
import com.evroute.iam.domain.model.entity.FavoriteStation;

public interface SaveFavoriteStationUseCase {

    FavoriteStation execute(SaveFavoriteStationCommand command);
}
