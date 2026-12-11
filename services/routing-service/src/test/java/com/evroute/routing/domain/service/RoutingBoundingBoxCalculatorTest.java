package com.evroute.routing.domain.service;

import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.common.model.BoundingBox;
import com.evroute.routing.common.model.GeoPoint;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class RoutingBoundingBoxCalculatorTest {

    private final RoutingBoundingBoxCalculator calculator = new RoutingBoundingBoxCalculator();

    @Test
    void computeEnvelope_shouldExpandTwoPointsByBufferDegrees() {
        GeoPoint hoanKiem = new GeoPoint(21.0285, 105.8542);
        GeoPoint myDinh = new GeoPoint(21.0205, 105.7640);

        BoundingBox box = calculator.computeEnvelope(hoanKiem, myDinh, 0.015);

        assertThat(box.minLongitude()).isCloseTo(105.7490, within(1e-6));
        assertThat(box.maxLongitude()).isCloseTo(105.8692, within(1e-6));
        assertThat(box.minLatitude()).isCloseTo(21.0055, within(1e-6));
        assertThat(box.maxLatitude()).isCloseTo(21.0435, within(1e-6));
    }

    @Test
    void computeEnvelope_shouldClampToWorldBounds() {
        GeoPoint nearEdge = new GeoPoint(89.99, 179.99);

        BoundingBox box = calculator.computeEnvelope(nearEdge, nearEdge, 0.05);

        assertThat(box.maxLatitude()).isEqualTo(90.0);
        assertThat(box.maxLongitude()).isEqualTo(180.0);
    }

    @Test
    void computeEnvelope_shouldRejectEmptyPointsOrNonPositiveBuffer() {
        GeoPoint point = new GeoPoint(21.0285, 105.8542);

        assertThatThrownBy(() -> calculator.computeEnvelope(List.of(), 0.015))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> calculator.computeEnvelope(point, point, 0.0))
                .isInstanceOf(DomainException.class);
    }
}
