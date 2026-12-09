package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.usecase.ListAdministrativeAreasUseCase;

import com.evroute.charging.application.dto.ListAdministrativeAreasQuery;
import com.evroute.charging.domain.model.entity.AdministrativeArea;
import com.evroute.charging.domain.port.out.ReferenceDataQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ListAdministrativeAreasUseCaseImpl implements ListAdministrativeAreasUseCase {

    private final ReferenceDataQueryPort referenceDataQueryPort;

    @Override
    @Transactional(readOnly = true)
    public List<AdministrativeArea> execute(ListAdministrativeAreasQuery query) {
        Objects.requireNonNull(query, "query must not be null");
        return referenceDataQueryPort.findAdministrativeAreas(query.cityName(), query.activeOnly());
    }
}
