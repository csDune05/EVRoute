package com.evroute.routing.infrastructure.persistence.query;

import com.evroute.routing.domain.model.valueobject.GeoLineString;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WktLineStringParserTest {

    @Test
    void parse_shouldExtractLonLatPairsIntoGeoPoints() {
        GeoLineString line = WktLineStringParser.parse(
                "LINESTRING(105.854165 21.028511,105.850100 21.028700)"
        );

        assertThat(line).isNotNull();
        assertThat(line.points()).hasSize(2);
        assertThat(line.points().getFirst().longitude()).isEqualTo(105.854165);
        assertThat(line.points().getFirst().latitude()).isEqualTo(21.028511);
        assertThat(line.points().getLast().longitude()).isEqualTo(105.850100);
        assertThat(line.points().getLast().latitude()).isEqualTo(21.028700);
    }

    @Test
    void mergeOrderedEdges_shouldDeduplicateSharedJunctionVertices() {
        List<String> edges = List.of(
                "LINESTRING(105.850 21.028,105.845 21.028)",
                "LINESTRING(105.845 21.028,105.840 21.027)"
        );

        GeoLineString merged = WktLineStringParser.mergeOrderedEdges(edges);

        assertThat(merged).isNotNull();
        assertThat(merged.points()).hasSize(3);
        assertThat(merged.points().get(1).longitude()).isEqualTo(105.845);
        assertThat(merged.points().get(2).longitude()).isEqualTo(105.840);
    }

    @Test
    void parse_shouldReturnNullForBlankOrNonLineStringInput() {
        assertThat(WktLineStringParser.parse(null)).isNull();
        assertThat(WktLineStringParser.parse("   ")).isNull();
        assertThat(WktLineStringParser.parse("LINESTRING EMPTY")).isNull();
    }
}
