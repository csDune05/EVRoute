package com.evroute.charging.application.usecase;

import com.evroute.charging.application.dto.ListOperatorsQuery;
import com.evroute.charging.domain.model.entity.Operator;

import java.util.List;

public interface ListOperatorsUseCase {

    List<Operator> execute(ListOperatorsQuery query);
}
