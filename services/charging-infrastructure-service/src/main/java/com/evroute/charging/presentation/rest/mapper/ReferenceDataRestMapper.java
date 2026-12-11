package com.evroute.charging.presentation.rest.mapper;

import com.evroute.charging.application.dto.HealthStatusResult;
import com.evroute.charging.domain.model.entity.AdministrativeArea;
import com.evroute.charging.domain.model.entity.ConnectorType;
import com.evroute.charging.domain.model.entity.Operator;
import com.evroute.charging.presentation.rest.dto.response.AdministrativeAreaResponse;
import com.evroute.charging.presentation.rest.dto.response.ConnectorTypeResponse;
import com.evroute.charging.presentation.rest.dto.response.HealthResponse;
import com.evroute.charging.presentation.rest.dto.response.OperatorResponse;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ReferenceDataRestMapper {

    public HealthResponse toHealthResponse(HealthStatusResult result) {
        return new HealthResponse(result.status(), result.service(), result.timestamp());
    }

    public List<OperatorResponse> toOperatorResponses(List<Operator> operators) {
        return operators.stream()
                .map(operator -> new OperatorResponse(
                        operator.id(),
                        operator.name(),
                        operator.websiteUrl(),
                        operator.phoneNumber()
                ))
                .toList();
    }

    public List<ConnectorTypeResponse> toConnectorTypeResponses(List<ConnectorType> connectorTypes) {
        return connectorTypes.stream()
                .map(connectorType -> new ConnectorTypeResponse(
                        connectorType.id(),
                        connectorType.code(),
                        connectorType.displayName(),
                        connectorType.description()
                ))
                .toList();
    }

    public List<AdministrativeAreaResponse> toAdministrativeAreaResponses(List<AdministrativeArea> areas) {
        return areas.stream()
                .map(area -> new AdministrativeAreaResponse(
                        area.id(),
                        area.code(),
                        area.name(),
                        area.cityName(),
                        area.areaType(),
                        area.active()
                ))
                .toList();
    }
}
