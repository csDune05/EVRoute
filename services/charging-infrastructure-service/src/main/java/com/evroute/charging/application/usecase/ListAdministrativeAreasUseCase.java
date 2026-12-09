package com.evroute.charging.application.usecase;

import com.evroute.charging.application.dto.ListAdministrativeAreasQuery;
import com.evroute.charging.domain.model.entity.AdministrativeArea;

import java.util.List;

public interface ListAdministrativeAreasUseCase {

    List<AdministrativeArea> execute(ListAdministrativeAreasQuery query);
}
