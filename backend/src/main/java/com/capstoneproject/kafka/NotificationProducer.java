package com.capstoneproject.kafka;

import com.capstoneproject.dto.NotificationMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class NotificationProducer {

    private static final Logger log = LoggerFactory.getLogger(NotificationProducer.class);
    private static final String TOPIC = "tax-notifications";

    private final KafkaTemplate<String, NotificationMessage> kafkaTemplate;

    public NotificationProducer(KafkaTemplate<String, NotificationMessage> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void send(UUID userId, String type, String message) {
        NotificationMessage msg = new NotificationMessage(userId, type, message);
        kafkaTemplate.send(TOPIC, userId.toString(), msg);
        log.info("Notification event published for user: {} type: {}", userId, type);
    }
}