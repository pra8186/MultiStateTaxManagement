package com.capstoneproject.service;

import com.capstoneproject.dto.ResolvedReportDates;
import com.capstoneproject.kafka.ReportJobProducer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class TaxReportDownloadService {

    private static final Logger log = LoggerFactory.getLogger(TaxReportDownloadService.class);

    private final TaxReportService taxReportService;
    private final ReportJobProducer reportJobProducer;

    public TaxReportDownloadService(TaxReportService taxReportService,
                                    ReportJobProducer reportJobProducer) {
        this.taxReportService = taxReportService;
        this.reportJobProducer = reportJobProducer;
    }

    public void requestReportDownload(LocalDate startDate, LocalDate endDate) {
        ResolvedReportDates resolved = taxReportService.resolveReportDatesForCurrentUser(startDate, endDate);
        reportJobProducer.sendReportJob(resolved.userId(), resolved.startDate(), resolved.endDate());
        log.info("Report download queued for user {} from {} to {}",
                resolved.userId(), resolved.startDate(), resolved.endDate());
    }
}
