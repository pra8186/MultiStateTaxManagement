package com.capstoneproject.service;

import com.capstoneproject.dto.TaxReportResult;
import com.capstoneproject.entity.User;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class TaxReportEmailService {

    private static final Logger log = LoggerFactory.getLogger(TaxReportEmailService.class);

    private final JavaMailSender mailSender;
    private final TaxReportPdfService taxReportPdfService;
    private final String mailFrom;

    public TaxReportEmailService(
            JavaMailSender mailSender,
            TaxReportPdfService taxReportPdfService,
            @Value("${app.mail.from}") String mailFrom) {
        this.mailSender = mailSender;
        this.taxReportPdfService = taxReportPdfService;
        this.mailFrom = mailFrom;
    }

    public void sendReportEmail(User user, TaxReportResult report, byte[] pdfBytes) {
        String fileName = taxReportPdfService.buildFileName(report);
        String subject = String.format(
                "Your Multi-State Tax Calculator report (%s to %s)",
                report.startDate(),
                report.endDate());
        String body = String.format(
                "Hi %s,%n%n"
                        + "Your requested tax report for %s through %s is attached as a PDF.%n%n"
                        + "Open the attachment to review summary totals, work day entries, "
                        + "and year-wise breakdown for your selected range.%n%n"
                        + "If you did not request this report, please sign in and review your account activity.%n%n"
                        + "— Multi-State Tax Calculator",
                user.getFirstName(),
                report.startDate(),
                report.endDate());

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            helper.setFrom(mailFrom);
            helper.setTo(user.getEmail());
            helper.setSubject(subject);
            helper.setText(body);
            helper.addAttachment(fileName, new ByteArrayResource(pdfBytes));
            mailSender.send(message);
            log.info("Tax report email sent to user {} at {}", user.getUserId(), user.getEmail());
        } catch (MessagingException ex) {
            throw new IllegalStateException("Failed to send tax report email", ex);
        }
    }
}
