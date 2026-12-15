package com.evroute.charging.domain.port.out;

import java.util.UUID;

public interface StationImageStoragePort {

    String uploadStationImage(UUID stationId, byte[] content, String contentType, String extension);

    void deleteByPublicUrlIfManaged(String imageUrl);
}
