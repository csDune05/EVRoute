package com.evroute.charging.presentation.rest;

import com.evroute.charging.application.dto.ListAdministrativeAreasQuery;
import com.evroute.charging.application.dto.ListOperatorsQuery;
import com.evroute.charging.application.usecase.ListAdministrativeAreasUseCase;
import com.evroute.charging.application.usecase.ListConnectorTypesUseCase;
import com.evroute.charging.application.usecase.ListOperatorsUseCase;
import com.evroute.charging.presentation.rest.dto.AdministrativeAreaResponse;
import com.evroute.charging.presentation.rest.dto.ConnectorTypeResponse;
import com.evroute.charging.presentation.rest.dto.OperatorResponse;
import com.evroute.charging.presentation.rest.mapper.ReferenceDataRestMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ReferenceDataController {

    private final ListOperatorsUseCase listOperatorsUseCase;
    private final ListConnectorTypesUseCase listConnectorTypesUseCase;
    private final ListAdministrativeAreasUseCase listAdministrativeAreasUseCase;
    private final ReferenceDataRestMapper mapper;

    @GetMapping("/operators")
    public List<OperatorResponse> listOperators(
            @RequestParam(name = "q", required = false) String prefixQuery
    ) {
        return mapper.toOperatorResponses(
                listOperatorsUseCase.execute(new ListOperatorsQuery(prefixQuery))
        );
    }

    @GetMapping("/connector-types")
    public List<ConnectorTypeResponse> listConnectorTypes() {
        return mapper.toConnectorTypeResponses(listConnectorTypesUseCase.execute());
    }

    @GetMapping("/administrative-areas")
    public List<AdministrativeAreaResponse> listAdministrativeAreas(
            @RequestParam(name = "cityName", required = false) String cityName,
            @RequestParam(name = "activeOnly", defaultValue = "true") boolean activeOnly
    ) {
        return mapper.toAdministrativeAreaResponses(
                listAdministrativeAreasUseCase.execute(
                        new ListAdministrativeAreasQuery(cityName, activeOnly)
                )
        );
    }
}
