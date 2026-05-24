package com.capstoneproject.kafka;

import com.capstoneproject.dto.ReportJobMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.UUID;

@Component
public class ReportJobProducer {

    private static final Logger log = LoggerFactory.getLogger(ReportJobProducer.class);
    private static final String TOPIC = "tax-report-jobs";

    private final KafkaTemplate<String, ReportJobMessage> kafkaTemplate;

    public ReportJobProducer(KafkaTemplate<String, ReportJobMessage> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendReportJob(UUID userId, LocalDate startDate, LocalDate endDate) {
        ReportJobMessage message = new ReportJobMessage(
                userId,
                ReportJobMessage.TYPE_REPORT,
                startDate,
                endDate);
        kafkaTemplate.send(TOPIC, userId.toString(), message);
        log.info("Report job published for user {} from {} to {}", userId, startDate, endDate);
    }
}
