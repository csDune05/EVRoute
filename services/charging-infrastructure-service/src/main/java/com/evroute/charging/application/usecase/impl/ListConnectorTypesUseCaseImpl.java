package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.usecase.ListConnectorTypesUseCase;

import com.evroute.charging.domain.model.entity.ConnectorType;
import com.evroute.charging.domain.port.out.ReferenceDataQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ListConnectorTypesUseCaseImpl implements ListConnectorTypesUseCase {

    private final ReferenceDataQueryPort referenceDataQueryPort;

    @Override
    @Transactional(readOnly = true)
    public List<ConnectorType> execute() {
        return referenceDataQueryPort.findConnectorTypes();
    }
}
