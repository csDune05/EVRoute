package com.evroute.charging.infrastructure.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic stationProfileTopic(ChargingProperties properties) {
        ChargingProperties.KafkaProperties kafka = properties.kafka();

        return TopicBuilder.name(kafka.stationProfileTopic())
                .partitions(kafka.topicPartitions())
                .replicas(kafka.topicReplicas())
                .compact()
                .build();
    }

    @Bean
    public NewTopic stationAvailabilityTopic(ChargingProperties properties) {
        ChargingProperties.KafkaProperties kafka = properties.kafka();

        return TopicBuilder.name(kafka.stationAvailabilityTopic())
                .partitions(kafka.topicPartitions())
                .replicas(kafka.topicReplicas())
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, TopicConfig.CLEANUP_POLICY_DELETE)
                .config(TopicConfig.RETENTION_MS_CONFIG, String.valueOf(kafka.availabilityRetentionMs()))
                .build();
    }
}
