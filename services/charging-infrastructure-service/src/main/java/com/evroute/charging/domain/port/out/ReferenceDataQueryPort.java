package com.evroute.charging.domain.port.out;

import com.evroute.charging.domain.model.entity.AdministrativeArea;
import com.evroute.charging.domain.model.entity.ConnectorType;
import com.evroute.charging.domain.model.entity.Operator;

import java.util.List;

public interface ReferenceDataQueryPort {

    List<Operator> findOperators(String prefixQuery);

    List<ConnectorType> findConnectorTypes();

    List<AdministrativeArea> findAdministrativeAreas(String cityName, boolean activeOnly);
}
