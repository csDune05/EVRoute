package com.evroute.routing.domain.model;

import com.evroute.routing.common.error.CommonErrorCode;
import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.common.error.FieldViolation;
import com.evroute.routing.common.model.BoundingBox;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.error.RouteErrorCode;
import com.evroute.routing.domain.model.entity.VehicleProfile;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DomainModelsInvariantTest {

    @Test
    void geoPoint_shouldRejectOutOfRangeCoordinates() {
        assertThatThrownBy(() -> new GeoPoint(91.0, 105.85))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(CommonErrorCode.INVALID_REQUEST);

        assertThatThrownBy(() -> new GeoPoint(21.02, -181.0))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(CommonErrorCode.INVALID_REQUEST);
    }

    @Test
    void boundingBox_shouldAcceptValidBoxAndRejectInvertedBounds() {
        BoundingBox hanoiBox = new BoundingBox(105.7, 20.9, 106.0, 21.1);

        assertThat(hanoiBox.minLongitude()).isEqualTo(105.7);
        assertThat(hanoiBox.maxLatitude()).isEqualTo(21.1);

        assertThatThrownBy(() -> new BoundingBox(106.0, 20.9, 105.7, 21.1))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(CommonErrorCode.INVALID_REQUEST);
    }

    @Test
    void vehicleProfileCode_shouldNormalizeCaseAndRejectUnknownCode() {
        assertThat(VehicleProfileCode.fromCode(" car ")).isEqualTo(VehicleProfileCode.CAR);
        assertThat(VehicleProfileCode.fromCode("motorcycle")).isEqualTo(VehicleProfileCode.MOTORCYCLE);

        assertThatThrownBy(() -> VehicleProfileCode.fromCode("BICYCLE"))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(CommonErrorCode.INVALID_REQUEST);
    }

    @Test
    void vehicleProfile_shouldTrimNameAndRejectInvalidIdOrBlankName() {
        VehicleProfile profile = new VehicleProfile((short) 1, VehicleProfileCode.CAR, "  Ô tô  ", true);

        assertThat(profile.id()).isEqualTo((short) 1);
        assertThat(profile.name()).isEqualTo("Ô tô");

        assertThatThrownBy(() -> new VehicleProfile((short) 0, VehicleProfileCode.CAR, "Ô tô", true))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> new VehicleProfile((short) 1, VehicleProfileCode.CAR, "   ", true))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void routeErrorCode_shouldExposeExpectedHttpStatusesAndCodes() {
        assertThat(RouteErrorCode.ROUTE_NOT_FOUND.httpStatus()).isEqualTo(404);
        assertThat(RouteErrorCode.NO_SUITABLE_STATION_FOUND.httpStatus()).isEqualTo(404);
        assertThat(RouteErrorCode.UNREACHABLE_WITH_BATTERY.httpStatus()).isEqualTo(422);
    }

    @Test
    void domainException_shouldAggregateMultipleFieldViolations() {
        List<FieldViolation> violations = List.of(
                new FieldViolation("origin.latitude", "phải nằm trong khoảng [-90, 90]"),
                new FieldViolation("vehicleProfile", "không được để trống")
        );

        DomainException exception = DomainException.invalidFields(violations);

        assertThat(exception.errorCode()).isEqualTo(CommonErrorCode.INVALID_REQUEST);
        assertThat(exception.violations()).hasSize(2);
    }
}
