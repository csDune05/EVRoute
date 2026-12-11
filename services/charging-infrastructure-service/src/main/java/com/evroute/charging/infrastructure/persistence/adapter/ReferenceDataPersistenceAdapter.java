package com.evroute.charging.infrastructure.persistence.adapter;

import com.evroute.charging.domain.model.entity.AdministrativeArea;
import com.evroute.charging.domain.model.entity.ConnectorType;
import com.evroute.charging.domain.model.entity.Operator;
import com.evroute.charging.domain.port.out.ReferenceDataQueryPort;
import com.evroute.charging.infrastructure.persistence.entity.AdministrativeAreaJpaEntity;
import com.evroute.charging.infrastructure.persistence.entity.ConnectorTypeJpaEntity;
import com.evroute.charging.infrastructure.persistence.entity.OperatorJpaEntity;
import com.evroute.charging.infrastructure.persistence.repository.AdministrativeAreaJpaRepository;
import com.evroute.charging.infrastructure.persistence.repository.ConnectorTypeJpaRepository;
import com.evroute.charging.infrastructure.persistence.repository.OperatorJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ReferenceDataPersistenceAdapter implements ReferenceDataQueryPort {

    private final OperatorJpaRepository operatorRepository;
    private final ConnectorTypeJpaRepository connectorTypeRepository;
    private final AdministrativeAreaJpaRepository administrativeAreaRepository;

    @Override
    public List<Operator> findOperators(String prefixQuery) {
        List<OperatorJpaEntity> entities = (prefixQuery == null || prefixQuery.isBlank())
                ? operatorRepository.findAllByOrderByNameAsc()
                : operatorRepository.findByNameStartingWithIgnoreCaseOrderByNameAsc(prefixQuery);

        return entities.stream()
                .map(ReferenceDataPersistenceAdapter::toOperator)
                .toList();
    }

    @Override
    public List<ConnectorType> findConnectorTypes() {
        return connectorTypeRepository.findAllByOrderByDisplayNameAsc()
                .stream()
                .map(ReferenceDataPersistenceAdapter::toConnectorType)
                .toList();
    }

    @Override
    public List<AdministrativeArea> findAdministrativeAreas(String cityName, boolean activeOnly) {
        List<AdministrativeAreaJpaEntity> entities = queryAdministrativeAreas(cityName, activeOnly);

        return entities.stream()
                .map(ReferenceDataPersistenceAdapter::toAdministrativeArea)
                .toList();
    }

    private List<AdministrativeAreaJpaEntity> queryAdministrativeAreas(String cityName, boolean activeOnly) {
        if (cityName == null || cityName.isBlank()) {
            return activeOnly
                    ? administrativeAreaRepository.findByActiveTrueOrderByCityNameAscNameAsc()
                    : administrativeAreaRepository.findAllByOrderByCityNameAscNameAsc();
        }

        return activeOnly
                ? administrativeAreaRepository.findByCityNameAndActiveTrueOrderByCityNameAscNameAsc(cityName)
                : administrativeAreaRepository.findByCityNameOrderByCityNameAscNameAsc(cityName);
    }

    private static Operator toOperator(OperatorJpaEntity entity) {
        return new Operator(
                entity.getId(),
                entity.getName(),
                entity.getWebsiteUrl(),
                entity.getPhoneNumber()
        );
    }

    private static ConnectorType toConnectorType(ConnectorTypeJpaEntity entity) {
        return new ConnectorType(
                entity.getId().intValue(),
                entity.getCode(),
                entity.getDisplayName(),
                entity.getDescription()
        );
    }

    private static AdministrativeArea toAdministrativeArea(AdministrativeAreaJpaEntity entity) {
        return new AdministrativeArea(
                entity.getId().intValue(),
                entity.getCode(),
                entity.getName(),
                entity.getCityName(),
                entity.getAreaType(),
                entity.isActive()
        );
    }
}
