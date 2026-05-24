package com.capstoneproject.kafka;

import com.capstoneproject.dto.NotificationMessage;
import com.capstoneproject.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationConsumer.class);

    private final NotificationService notificationService;

    public NotificationConsumer(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = "tax-notifications", groupId = "notification-service")
    public void consume(NotificationMessage message) {
        log.info("Notification received from Kafka for user: {} type: {}", message.userId(), message.type());
        notificationService.save(message.userId(), message.type(), message.message());
    }
}