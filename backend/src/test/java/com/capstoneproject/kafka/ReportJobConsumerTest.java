package com.capstoneproject.service;

import com.capstoneproject.dto.TaxReportResult;
import com.capstoneproject.entity.User;
import com.capstoneproject.kafka.NotificationProducer;
import com.capstoneproject.kafka.ReportJobConsumer;
import com.capstoneproject.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportJobConsumerTest {

    @Mock
    private TaxReportService taxReportService;

    @Mock
    private TaxReportPdfService taxReportPdfService;

    @Mock
    private TaxReportEmailService taxReportEmailService;

    @Mock
    private NotificationProducer notificationProducer;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ReportJobConsumer consumer;

    @Test
    void processesReportJobAndSendsNotification() {
        UUID userId = UUID.randomUUID();
        LocalDate start = LocalDate.of(2025, 1, 1);
        LocalDate end = LocalDate.of(2025, 6, 30);
        User user = new User("user@example.com", "hash", "Jane", "Doe", "enc");
        user.setEmail("user@example.com");

        TaxReportResult report = new TaxReportResult(
                start, end, Collections.emptyList(),
                BigDecimal.TEN, BigDecimal.ONE, BigDecimal.valueOf(9),
                Collections.emptyList());

        when(taxReportService.generateReportForUser(userId, start, end)).thenReturn(report);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(taxReportPdfService.generatePdf(report)).thenReturn(new byte[] {1, 2, 3});

        consumer.consume(new com.capstoneproject.dto.ReportJobMessage(
                userId, "Report", start, end));

        verify(taxReportEmailService).sendReportEmail(eq(user), eq(report), any(byte[].class));
        verify(notificationProducer).send(
                eq(userId),
                eq("Report"),
                eq("Your tax report PDF for 2025-01-01 to 2025-06-30 was sent to your registered email id user@example.com."));
    }

    @Test
    void ignoresUnsupportedJobTypes() {
        consumer.consume(new com.capstoneproject.dto.ReportJobMessage(
                UUID.randomUUID(), "OTHER", LocalDate.now(), LocalDate.now()));

        verify(taxReportService, org.mockito.Mockito.never()).generateReportForUser(any(), any(), any());
    }
}
