package com.capstoneproject.kafka;

import com.capstoneproject.dto.ReportJobMessage;
import com.capstoneproject.dto.TaxReportResult;
import com.capstoneproject.entity.User;
import com.capstoneproject.repository.UserRepository;
import com.capstoneproject.service.TaxReportEmailService;
import com.capstoneproject.service.TaxReportPdfService;
import com.capstoneproject.service.TaxReportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ReportJobConsumer {

    private static final Logger log = LoggerFactory.getLogger(ReportJobConsumer.class);

    private final TaxReportService taxReportService;
    private final TaxReportPdfService taxReportPdfService;
    private final TaxReportEmailService taxReportEmailService;
    private final NotificationProducer notificationProducer;
    private final UserRepository userRepository;

    public ReportJobConsumer(TaxReportService taxReportService,
                               TaxReportPdfService taxReportPdfService,
                               TaxReportEmailService taxReportEmailService,
                               NotificationProducer notificationProducer,
                               UserRepository userRepository) {
        this.taxReportService = taxReportService;
        this.taxReportPdfService = taxReportPdfService;
        this.taxReportEmailService = taxReportEmailService;
        this.notificationProducer = notificationProducer;
        this.userRepository = userRepository;
    }

    @KafkaListener(topics = "tax-report-jobs", groupId = "report-job-service")
    public void consume(ReportJobMessage message) {
        if (!ReportJobMessage.TYPE_REPORT.equals(message.type())) {
            log.debug("Ignoring report job with unsupported type: {}", message.type());
            return;
        }

        log.info("Report job received for user {} from {} to {}",
                message.userId(), message.startDate(), message.endDate());

        try {
            TaxReportResult report = taxReportService.generateReportForUser(
                    message.userId(), message.startDate(), message.endDate());

            User user = userRepository.findById(message.userId())
                    .orElseThrow(() -> new IllegalStateException("User not found: " + message.userId()));

            byte[] pdfBytes = taxReportPdfService.generatePdf(report);
            taxReportEmailService.sendReportEmail(user, report, pdfBytes);

            String notificationMessage = String.format(
                    "Your tax report PDF for %s to %s was sent to your registered email id %s.",
                    report.startDate(),
                    report.endDate(),
                    user.getEmail());
            notificationProducer.send(message.userId(), ReportJobMessage.TYPE_REPORT, notificationMessage);
        } catch (Exception ex) {
            log.error("Failed to process report job for user {}", message.userId(), ex);
        }
    }
}
