package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.dto.ListOperatorsQuery;
import com.evroute.charging.application.usecase.ListOperatorsUseCase;
import com.evroute.charging.domain.model.entity.Operator;
import com.evroute.charging.domain.port.out.ReferenceDataQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ListOperatorsUseCaseImpl implements ListOperatorsUseCase {

    private final ReferenceDataQueryPort referenceDataQueryPort;

    @Override
    @Transactional(readOnly = true)
    public List<Operator> execute(ListOperatorsQuery query) {
        Objects.requireNonNull(query, "query must not be null");

        return referenceDataQueryPort.findOperators(query.prefixQuery());
    }
}
