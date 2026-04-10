package com.capstoneproject.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "state_tax_brackets", indexes = {
        @Index(name = "idx_state_tax_brackets_state_year", columnList = "state_code, tax_year"),
        @Index(name = "idx_state_tax_brackets_state_year_status", columnList = "state_code, tax_year, filing_status")
})
public class StateTaxBracket {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "bracket_id", nullable = false, updatable = false)
    private UUID bracketId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "state_code", referencedColumnName = "state_code", nullable = false,
            foreignKey = @ForeignKey(foreignKeyDefinition = "FOREIGN KEY (state_code) REFERENCES states(state_code) ON DELETE RESTRICT"))
    private State state;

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

    protected StateTaxBracket() {
    }

    public StateTaxBracket(State state, FilingStatus filingStatus, int taxYear,
                           BigDecimal incomeMin, BigDecimal incomeMax, BigDecimal rate) {
        this.state = state;
        this.filingStatus = filingStatus;
        this.taxYear = taxYear;
        this.incomeMin = incomeMin;
        this.incomeMax = incomeMax;
        this.rate = rate;
    }

    public UUID getBracketId() {
        return bracketId;
    }

    public State getState() {
        return state;
    }

    public void setState(State state) {
        this.state = state;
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