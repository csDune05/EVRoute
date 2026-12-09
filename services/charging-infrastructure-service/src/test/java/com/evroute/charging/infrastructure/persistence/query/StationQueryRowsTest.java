package com.evroute.charging.infrastructure.persistence.query;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StationQueryRowsTest {

    @Mock
    private ResultSet resultSet;

    @Test
    void readNullableInt_shouldSupportPostgresSmallintIntAndNullWithoutNumberClassCast() throws SQLException {
        when(resultSet.getObject("area_id")).thenReturn((short) 12);
        when(resultSet.getObject("total_port_count")).thenReturn(4);
        when(resultSet.getObject("available_port_count")).thenReturn(null);

        assertThat(StationQueryRows.readNullableInt(resultSet, "area_id")).isEqualTo(12);
        assertThat(StationQueryRows.readNullableInt(resultSet, "total_port_count")).isEqualTo(4);
        assertThat(StationQueryRows.readNullableInt(resultSet, "available_port_count")).isNull();

        verify(resultSet).getObject("area_id");
        verify(resultSet).getObject("total_port_count");
        verify(resultSet).getObject("available_port_count");
    }

    @Test
    void readNullableDouble_shouldSupportDoubleBigDecimalAndNullWithoutNumberClassCast() throws SQLException {
        when(resultSet.getObject("distance_double")).thenReturn(842.6);
        when(resultSet.getObject("distance_decimal")).thenReturn(new BigDecimal("125.5"));
        when(resultSet.getObject("distance_null")).thenReturn(null);

        assertThat(StationQueryRows.readNullableDouble(resultSet, "distance_double")).isEqualTo(842.6);
        assertThat(StationQueryRows.readNullableDouble(resultSet, "distance_decimal")).isEqualTo(125.5);
        assertThat(StationQueryRows.readNullableDouble(resultSet, "distance_null")).isNull();

        verify(resultSet).getObject("distance_double");
        verify(resultSet).getObject("distance_decimal");
        verify(resultSet).getObject("distance_null");
    }
}
