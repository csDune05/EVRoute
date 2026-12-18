package com.evroute.charging.infrastructure.persistence.query;

import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.DayOfWeekCode;
import com.evroute.charging.domain.enums.OpeningPeriodType;
import com.evroute.charging.domain.enums.ServicePriceType;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class StationQueryRows {

    private StationQueryRows() {
    }

    public record StationCoreRow(
            UUID id,
            String name,
            String addressText,
            BigDecimal latitude,
            BigDecimal longitude,
            Integer areaId,
            String areaCode,
            String areaName,
            String areaCityName,
            String areaType,
            String timezone,
            StationStatus status,
            boolean bookable,
            String phoneNumber,
            String imageUrl,
            Instant lastVerifiedAt,
            Instant createdAt,
            Instant updatedAt,
            Double distanceMeters
    ) {
    }

    public record StationServiceRow(
            UUID serviceId,
            UUID stationId,
            UUID operatorId,
            String operatorName,
            StationServiceType serviceType,
            StationServiceStatus status,
            Instant statusUpdatedAt,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record ChargingCapabilityRow(
            UUID id,
            UUID stationServiceId,
            UUID stationId,
            String connectorCode,
            String connectorDisplayName,
            ChargingCurrentType currentType,
            BigDecimal maxPowerKw,
            Integer totalChargerCount,
            Integer operationalChargerCount,
            Integer totalPortCount,
            Integer operationalPortCount,
            Integer availablePortCount,
            Instant availabilityObservedAt,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record SwapCapabilityRow(
            UUID id,
            UUID stationServiceId,
            UUID stationId,
            String compatibleBatteryType,
            BigDecimal batteryCapacityKwh,
            Integer totalCabinetCount,
            Integer operationalCabinetCount,
            Integer totalSlotCount,
            Integer operationalSlotCount,
            Integer readyBatteryCount,
            Instant availabilityObservedAt,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record ServicePriceRow(
            UUID id,
            UUID stationServiceId,
            UUID stationId,
            ServicePriceType priceType,
            BigDecimal amount,
            String currency,
            LocalTime startTime,
            LocalTime endTime,
            String description,
            Instant updatedAt
    ) {
    }

    public record OpeningPeriodRow(
            UUID stationId,
            DayOfWeekCode dayOfWeek,
            int periodNumber,
            OpeningPeriodType periodType,
            LocalTime opensAt,
            LocalTime closesAt
    ) {
    }

    public static Instant readInstant(ResultSet rs, String column) throws SQLException {
        OffsetDateTime odt = rs.getObject(column, OffsetDateTime.class);
        return odt != null ? odt.toInstant() : null;
    }

    public static LocalTime readLocalTime(ResultSet rs, String column) throws SQLException {
        return rs.getObject(column, LocalTime.class);
    }

    public static Integer readNullableInt(ResultSet rs, String column) throws SQLException {
        Object value = rs.getObject(column);
        return value instanceof Number number ? number.intValue() : null;
    }

    public static Double readNullableDouble(ResultSet rs, String column) throws SQLException {
        Object value = rs.getObject(column);
        return value instanceof Number number ? number.doubleValue() : null;
    }

    public static UUID readUuid(ResultSet rs, String column) throws SQLException {
        return rs.getObject(column, UUID.class);
    }

    public static StationCoreRow mapStationCoreRow(ResultSet rs, boolean includeDistance) throws SQLException {
        return new StationCoreRow(
                readUuid(rs, "id"),
                rs.getString("name"),
                rs.getString("address_text"),
                rs.getBigDecimal("latitude"),
                rs.getBigDecimal("longitude"),
                readNullableInt(rs, "area_id"),
                rs.getString("area_code"),
                rs.getString("area_name"),
                rs.getString("area_city_name"),
                rs.getString("area_type"),
                rs.getString("timezone"),
                StationStatus.valueOf(rs.getString("status")),
                rs.getBoolean("bookable"),
                rs.getString("phone_number"),
                rs.getString("image_url"),
                readInstant(rs, "last_verified_at"),
                readInstant(rs, "created_at"),
                readInstant(rs, "updated_at"),
                includeDistance ? readNullableDouble(rs, "distance_meters") : null
        );
    }
}
