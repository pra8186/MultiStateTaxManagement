package com.capstoneproject.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic notificationTopic() {
        return TopicBuilder
                .name("tax-notifications")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic reportJobTopic() {
        return TopicBuilder
                .name("tax-report-jobs")
                .partitions(3)
                .replicas(1)
                .build();
    }
}