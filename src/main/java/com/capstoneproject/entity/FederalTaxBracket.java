package com.capstoneproject.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "federal_tax_brackets", indexes = {
        @Index(name = "idx_federal_tax_brackets_year", columnList = "tax_year"),
        @Index(name = "idx_federal_tax_brackets__year_status", columnList = "tax_year, filing_status")
})
public class FederalTaxBracket {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "bracket_id", nullable = false, updatable = false)
    private UUID bracketId;

    @Enumerated(EnumType.STRING)
    @Column(name = "filing_status", nullable = false)
    private FilingStatus filingStatus;

    @Column(name = "tax_year", nullable = false)
    private int taxYear;

    @Column(name = "income_min", nullable = false)
    private BigDecimal incomeMin;

    @Column(name = "income_max", nullable = false)
    private BigDecimal incomeMax;

    @Column(name = "rate", nullable = false)
    private BigDecimal rate;

    protected FederalTaxBracket() {
    }

    public FederalTaxBracket(FilingStatus filingStatus, int taxYear,
                             BigDecimal incomeMin, BigDecimal incomeMax, BigDecimal rate) {
        this.filingStatus = filingStatus;
        this.taxYear = taxYear;
        this.incomeMin = incomeMin;
        this.incomeMax = incomeMax;
        this.rate = rate;
    }

    public UUID getBracketId() {
        return bracketId;
    }

    public FilingStatus getFilingStatus() {
        return filingStatus;
    }

    public void setFilingStatus(FilingStatus filingStatus) {
        this.filingStatus = filingStatus;
    }

    public int getTaxYear() {
        return taxYear;
    }

    public void setTaxYear(int taxYear) {
        this.taxYear = taxYear;
    }

    public BigDecimal getIncomeMin() {
        return incomeMin;
    }

    public void setIncomeMin(BigDecimal incomeMin) {
        this.incomeMin = incomeMin;
    }

    public BigDecimal getIncomeMax() {
        return incomeMax;
    }

    public void setIncomeMax(BigDecimal incomeMax) {
        this.incomeMax = incomeMax;
    }

    public BigDecimal getRate() {
        return rate;
    }

    public void setRate(BigDecimal rate) {
        this.rate = rate;
    }
}