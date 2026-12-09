package com.evroute.charging.application.usecase;

import com.evroute.charging.domain.model.entity.ConnectorType;

import java.util.List;

public interface ListConnectorTypesUseCase {

    List<ConnectorType> execute();
}
