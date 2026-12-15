package com.evroute.charging.infrastructure.storage;

import com.evroute.charging.common.error.CommonErrorCode;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.port.out.StationImageStoragePort;
import com.evroute.charging.infrastructure.config.ChargingProperties;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class MinioStationImageStorageAdapter implements StationImageStoragePort {

    private static final String STATION_OBJECT_PREFIX = "stations/";

    private final ObjectProvider<MinioClient> minioClientProvider;
    private final ChargingProperties properties;

    @Override
    public String uploadStationImage(UUID stationId, byte[] content, String contentType, String extension) {
        MinioClient client = minioClientProvider.getIfAvailable();
        ChargingProperties.MinioProperties minio = properties.minio();
        if (!minio.enabled() || client == null) {
            throw new DomainException(
                    CommonErrorCode.SERVICE_UNAVAILABLE,
                    "Dịch vụ lưu trữ ảnh MinIO hiện chưa được kích hoạt."
            );
        }

        String objectKey = STATION_OBJECT_PREFIX + stationId + "/" + UUID.randomUUID() + "." + extension;
        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(content)) {
            client.putObject(PutObjectArgs.builder()
                    .bucket(minio.bucket())
                    .object(objectKey)
                    .stream(inputStream, content.length, -1)
                    .contentType(contentType)
                    .build());

            return minio.normalizedPublicBaseUrl() + "/" + objectKey;
        } catch (Exception ex) {
            log.error("Failed to upload station image to MinIO [stationId={}, key={}]", stationId, objectKey, ex);
            throw new DomainException(
                    CommonErrorCode.SERVICE_UNAVAILABLE,
                    "Không thể tải ảnh trạm lên MinIO. Vui lòng thử lại sau."
            );
        }
    }

    @Override
    public void deleteByPublicUrlIfManaged(String imageUrl) {
        Optional<String> objectKeyOpt = extractManagedObjectKey(imageUrl, properties.minio().normalizedPublicBaseUrl());
        if (objectKeyOpt.isEmpty()) {
            return;
        }

        MinioClient client = minioClientProvider.getIfAvailable();
        if (!properties.minio().enabled() || client == null) {
            return;
        }

        String objectKey = objectKeyOpt.get();
        try {
            client.removeObject(RemoveObjectArgs.builder()
                    .bucket(properties.minio().bucket())
                    .object(objectKey)
                    .build());
            log.info("Deleted managed station image '{}' from MinIO.", objectKey);
        } catch (Exception ex) {
            log.warn("Failed to remove object '{}' from MinIO: {}", objectKey, ex.getMessage());
        }
    }

    static Optional<String> extractManagedObjectKey(String imageUrl, String normalizedPublicBaseUrl) {
        if (imageUrl == null || imageUrl.isBlank() || normalizedPublicBaseUrl == null || normalizedPublicBaseUrl.isBlank()) {
            return Optional.empty();
        }

        String prefix = normalizedPublicBaseUrl + "/";
        if (!imageUrl.startsWith(prefix)) {
            return Optional.empty();
        }

        String key = imageUrl.substring(prefix.length());
        if (key.isBlank() || key.contains("..")) {
            return Optional.empty();
        }

        return Optional.of(key);
    }
}
