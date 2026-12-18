package com.evroute.charging.infrastructure.persistence.query;

import com.evroute.charging.common.constants.VietnameseTextNormalizer;
import com.evroute.charging.common.model.BoundingBox;
import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.ServicePriceType;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;
import com.evroute.charging.domain.model.valueobject.StationSort;
import com.evroute.charging.infrastructure.persistence.query.StationFilterSqlBuilder.SqlFilterFragment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class StationFilterSqlBuilderTest {

    private static final Instant EVAL_TIME = Instant.parse("2026-12-08T03:00:00Z");

    private final StationFilterSqlBuilder builder = new StationFilterSqlBuilder();

    @ParameterizedTest
    @NullSource
    @ValueSource(booleans = {true, false})
    void buildWhereClause_shouldDistinguishExplicitBookableFromUnspecified(Boolean bookable) {
        StationFilterCriteria criteria = StationFilterCriteria.builder().bookable(bookable).build();

        SqlFilterFragment fragment = builder.buildWhereClause(criteria, EVAL_TIME, false);

        assertThat(fragment.params().hasValue("bookable")).isEqualTo(bookable != null);
        if (bookable == null) {
            assertThat(fragment.whereClause()).doesNotContain("s.bookable");
        } else {
            assertThat(fragment.whereClause()).contains("s.bookable = :bookable");
            assertThat(fragment.params().getValue("bookable")).isEqualTo(bookable);
        }
    }

    @Test
    void vietnameseTranslateTables_shouldHaveIdenticalLength() {
        assertThat(VietnameseTextNormalizer.SQL_VIETNAMESE_ACCENTED.length())
                .isEqualTo(VietnameseTextNormalizer.SQL_VIETNAMESE_ASCII.length());
    }

    @Test
    void buildWhereClause_shouldDefaultToActiveStatusAndRequireCoordsWhenRequested() {
        StationFilterCriteria criteria = StationFilterCriteria.builder().build();

        SqlFilterFragment fragment = builder.buildWhereClause(criteria, EVAL_TIME, true);

        assertThat(fragment.whereClause())
                .contains("s.status::text IN (:statuses)")
                .contains("s.geom IS NOT NULL");
        assertThat(fragment.params().getValue("statuses")).isEqualTo(List.of("ACTIVE"));
    }

    @Test
    void buildWhereClause_shouldComposeBboxVietnameseSearchAndCoMatchedServiceCapabilityPrice() {
        UUID operatorId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        StationFilterCriteria criteria = StationFilterCriteria.builder()
                .searchQuery("Long Biên 100%")
                .boundingBox(new BoundingBox(105.70, 20.90, 106.00, 21.20))
                .administrativeAreaIds(List.of(12, 13))
                .operatorIds(List.of(operatorId))
                .serviceTypes(Set.of(StationServiceType.CAR_CHARGING))
                .connectorTypeCodes(List.of("ccs2"))
                .currentTypes(Set.of(ChargingCurrentType.DC))
                .minPowerKw(new BigDecimal("60"))
                .maxPowerKw(new BigDecimal("180"))
                .servicePriceType(ServicePriceType.PER_KWH)
                .maxPriceAmount(new BigDecimal("4000"))
                .hasPrice(true)
                .openNow(true)
                .includeUnknownOpeningHours(true)
                .build();

        SqlFilterFragment fragment = builder.buildWhereClause(criteria, EVAL_TIME, false);
        String sql = fragment.whereClause();

        assertThat(sql)
                .contains("ST_MakeEnvelope(:bboxMinLon, :bboxMinLat, :bboxMaxLon, :bboxMaxLat, 4326)")
                .contains("s.administrative_area_id IN (:administrativeAreaIds)")
                .contains("LIKE :searchPattern ESCAPE '\\'")
                .contains("FROM station_services ss WHERE ss.station_id = s.id")
                .contains("FROM charging_capabilities cc")
                .contains("UPPER(ct.code) IN (:connectorTypeCodes)")
                .contains("cc.max_power_kw >= :minPowerKw")
                .contains("cc.max_power_kw <= :maxPowerKw")
                .contains("sp.price_type::text = :priceType")
                .contains("sp.amount <= :maxPriceAmount")
                .contains("OR NOT EXISTS (SELECT 1 FROM station_opening_periods sop_any");

        assertThat(fragment.params().getValue("searchPattern")).isEqualTo("%long bien 100\\%%");
        assertThat(fragment.params().getValue("connectorTypeCodes")).isEqualTo(List.of("CCS2"));
        assertThat(fragment.params().getValue("bboxMinLon")).isEqualTo(105.70);
        assertThat(fragment.params().getValue("bboxMinLat")).isEqualTo(20.90);
    }

    @Test
    void resolveOrderByClause_shouldReturnWhitelistedStableOrderByClauses() {
        assertThat(StationSpatialQuery.resolveOrderByClause(StationSort.parse("name,asc")))
                .isEqualTo("ORDER BY s.name ASC, s.id ASC");
        assertThat(StationSpatialQuery.resolveOrderByClause(StationSort.parse("maxPowerKw,desc")))
                .isEqualTo("ORDER BY mp.max_power_kw DESC NULLS LAST, s.id ASC");
        assertThat(StationSpatialQuery.resolveOrderByClause(StationSort.parse("updatedAt,desc")))
                .isEqualTo("ORDER BY s.updated_at DESC, s.id ASC");
    }
}
