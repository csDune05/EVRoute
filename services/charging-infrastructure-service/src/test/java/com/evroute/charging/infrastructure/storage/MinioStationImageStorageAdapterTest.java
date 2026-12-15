package com.evroute.charging.infrastructure.storage;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class MinioStationImageStorageAdapterTest {

    @Test
    void extractManagedObjectKey_shouldMatchManagedUrlAndIgnoreExternalOrTraversalUrls() {
        String baseUrl = "http://localhost:8080/media";

        Optional<String> valid = MinioStationImageStorageAdapter.extractManagedObjectKey(
                "http://localhost:8080/media/stations/abc/photo.jpg",
                baseUrl
        );
        assertThat(valid).contains("stations/abc/photo.jpg");

        assertThat(MinioStationImageStorageAdapter.extractManagedObjectKey(
                "https://evsafe.io/_emdash/api/media/file/abc.jpg",
                baseUrl
        )).isEmpty();

        assertThat(MinioStationImageStorageAdapter.extractManagedObjectKey(
                "http://localhost:8080/media/stations/../secret.jpg",
                baseUrl
        )).isEmpty();
    }
}

