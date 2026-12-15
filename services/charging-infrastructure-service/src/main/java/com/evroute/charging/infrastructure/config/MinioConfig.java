package com.evroute.charging.infrastructure.config;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.SetBucketPolicyArgs;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@ConditionalOnProperty(prefix = "evroute.charging.minio", name = "enabled", havingValue = "true")
public class MinioConfig {

    private static final String PUBLIC_READ_POLICY_TEMPLATE = """
            {
              "Version": "2012-10-17",
              "Statement": [
                {
                  "Effect": "Allow",
                  "Principal": {"AWS": ["*"]},
                  "Action": ["s3:GetObject"],
                  "Resource": ["arn:aws:s3:::%s/*"]
                }
              ]
            }
            """;

    @Bean
    public MinioClient minioClient(ChargingProperties properties) {
        ChargingProperties.MinioProperties minio = properties.minio();

        return MinioClient.builder()
                .endpoint(minio.endpoint())
                .credentials(minio.accessKey(), minio.secretKey())
                .build();
    }

    @Bean
    public ApplicationRunner minioBucketInitializer(MinioClient minioClient, ChargingProperties properties) {
        return args -> ensureBucketReady(minioClient, properties.minio().bucket());
    }

    private void ensureBucketReady(MinioClient minioClient, String bucket) {
        try {
            boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            if (!exists) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                log.info("Created MinIO bucket '{}'.", bucket);
            }

            String policy = PUBLIC_READ_POLICY_TEMPLATE.formatted(bucket);
            minioClient.setBucketPolicy(SetBucketPolicyArgs.builder().bucket(bucket).config(policy).build());
            log.info("Verified MinIO bucket '{}' with public-read policy.", bucket);
        } catch (Exception ex) {
            log.warn("Could not initialize MinIO bucket '{}' at startup: {}", bucket, ex.getMessage());
        }
    }
}
