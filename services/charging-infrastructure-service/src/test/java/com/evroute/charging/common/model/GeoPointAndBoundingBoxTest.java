package com.evroute.charging.common.model;

import com.evroute.charging.common.constants.VietnameseTextNormalizer;
import com.evroute.charging.common.error.DomainException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeoPointAndBoundingBoxTest {

    @Test
    void geoPoint_shouldAcceptValidWgs84Coordinates() {
        GeoPoint point = new GeoPoint(21.028511, 105.804817);

        assertThat(point.latitude()).isEqualTo(21.028511);
        assertThat(point.longitude()).isEqualTo(105.804817);
    }

    @Test
    void geoPoint_shouldRejectOutOfRangeCoordinates() {
        assertThatThrownBy(() -> new GeoPoint(90.001, 105.8))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> {
                    DomainException domainEx = (DomainException) ex;
                    assertThat(domainEx.errorCode().code()).isEqualTo("INVALID_REQUEST");
                    assertThat(domainEx.violations()).extracting(v -> v.field()).containsExactly("latitude");
                });

        assertThatThrownBy(() -> new GeoPoint(21.0, 180.5))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void boundingBox_parse_shouldAcceptOrderedBoxAndRejectInvertedBox() {
        BoundingBox box = BoundingBox.parse("105.70,20.90,106.00,21.20");

        assertThat(box.minLongitude()).isEqualTo(105.70);
        assertThat(box.minLatitude()).isEqualTo(20.90);
        assertThat(box.maxLongitude()).isEqualTo(106.00);
        assertThat(box.maxLatitude()).isEqualTo(21.20);

        assertThatThrownBy(() -> BoundingBox.parse("106.00,20.90,105.70,21.20"))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> BoundingBox.parse("105.70,21.20,106.00,20.90"))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void pageMetadata_of_shouldComputeTotalPagesAndBoundariesCorrectly() {
        PageMetadata empty = PageMetadata.of(0, 20, 0);
        PageMetadata first = PageMetadata.of(0, 20, 1460);
        PageMetadata last = PageMetadata.of(72, 20, 1460);

        assertThat(empty.totalPages()).isZero();
        assertThat(empty.first()).isTrue();
        assertThat(empty.last()).isTrue();
        assertThat(first.totalPages()).isEqualTo(73);
        assertThat(first.first()).isTrue();
        assertThat(first.last()).isFalse();
        assertThat(last.first()).isFalse();
        assertThat(last.last()).isTrue();
    }

    @Test
    void vietnameseNormalizer_shouldStripAccentsAndKeepSqlTranslationMapsAligned() {
        assertThat(VietnameseTextNormalizer.normalize("  Đường  Nguyễn Văn Linh - Long Biên  "))
                .isEqualTo("duong nguyen van linh - long bien");
        assertThat(VietnameseTextNormalizer.SQL_VIETNAMESE_ACCENTED.length())
                .isEqualTo(VietnameseTextNormalizer.SQL_VIETNAMESE_ASCII.length());
    }
}
