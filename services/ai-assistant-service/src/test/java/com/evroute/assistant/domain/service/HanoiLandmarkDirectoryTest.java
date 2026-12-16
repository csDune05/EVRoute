package com.evroute.assistant.domain.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HanoiLandmarkDirectoryTest {

    private final HanoiLandmarkDirectory directory = new HanoiLandmarkDirectory();

    @Test
    void findBestMatch_shouldResolveVietnameseLandmarksWithAndWithoutAccents() {
        var hoanKiem = directory.findBestMatch("Ho Guom");
        var noiBai = directory.findBestMatch("Sân bay Nội Bài");
        var socSon = directory.findBestMatch("huyen soc son");

        assertThat(hoanKiem).isPresent();
        assertThat(hoanKiem.get().district()).isEqualTo("Hoàn Kiếm");
        assertThat(noiBai).isPresent();
        assertThat(noiBai.get().location().latitude()).isBetween(21.1, 21.3);
        assertThat(socSon).isPresent();
        assertThat(socSon.get().district()).isEqualTo("Sóc Sơn");
    }

    @Test
    void findBestMatch_shouldReturnEmptyForUnknownLocationOutsideHanoi() {
        assertThat(directory.findBestMatch("Sân bay Tân Sơn Nhất")).isEmpty();
        assertThat(directory.findBestMatch("   ")).isEmpty();
    }
}

