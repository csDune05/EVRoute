package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.dto.ListAdministrativeAreasQuery;
import com.evroute.charging.application.dto.ListOperatorsQuery;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.model.entity.AdministrativeArea;
import com.evroute.charging.domain.model.entity.ConnectorType;
import com.evroute.charging.domain.model.entity.Operator;
import com.evroute.charging.domain.port.out.ReferenceDataQueryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReferenceDataUseCasesTest {

    @Mock
    private ReferenceDataQueryPort referenceDataQueryPort;

    @Test
    void listOperators_shouldTrimPrefixAndDelegateToPort() {
        ListOperatorsUseCaseImpl useCase = new ListOperatorsUseCaseImpl(referenceDataQueryPort);
        Operator vinfast = new Operator(UUID.randomUUID(), "VinFast", "https://vgreen.net/vi", "1900232389");
        when(referenceDataQueryPort.findOperators("Vin")).thenReturn(List.of(vinfast));

        List<Operator> result = useCase.execute(new ListOperatorsQuery("  Vin  "));

        assertThat(result).containsExactly(vinfast);
        verify(referenceDataQueryPort).findOperators("Vin");
    }

    @Test
    void listOperators_shouldAllowNullPrefixAndRejectBlankOrOversizedPrefix() {
        ListOperatorsUseCaseImpl useCase = new ListOperatorsUseCaseImpl(referenceDataQueryPort);
        when(referenceDataQueryPort.findOperators(null)).thenReturn(List.of());

        assertThat(useCase.execute(new ListOperatorsQuery(null))).isEmpty();
        assertThatThrownBy(() -> new ListOperatorsQuery("   "))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> new ListOperatorsQuery("a".repeat(101)))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void listConnectorTypes_shouldReturnSortedConnectorTypesFromPort() {
        ListConnectorTypesUseCaseImpl useCase = new ListConnectorTypesUseCaseImpl(referenceDataQueryPort);
        ConnectorType ccs2 = new ConnectorType(1, "CCS2", "CCS Combo 2", "DC fast charging");
        when(referenceDataQueryPort.findConnectorTypes()).thenReturn(List.of(ccs2));

        List<ConnectorType> result = useCase.execute();

        assertThat(result).containsExactly(ccs2);
    }

    @Test
    void listAdministrativeAreas_shouldFilterByCityAndActiveFlagAndRejectBlankCity() {
        ListAdministrativeAreasUseCaseImpl useCase = new ListAdministrativeAreasUseCaseImpl(referenceDataQueryPort);
        AdministrativeArea longBien = new AdministrativeArea(12, "LONG_BIEN", "Long Biên", "Hà Nội", "DISTRICT", true);
        when(referenceDataQueryPort.findAdministrativeAreas("Hà Nội", true)).thenReturn(List.of(longBien));

        List<AdministrativeArea> result = useCase.execute(new ListAdministrativeAreasQuery("  Hà Nội  ", true));

        assertThat(result).containsExactly(longBien);
        assertThatThrownBy(() -> new ListAdministrativeAreasQuery("   ", true))
                .isInstanceOf(DomainException.class);
    }
}
