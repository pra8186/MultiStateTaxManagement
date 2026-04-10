package com.capstoneproject.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "state_standard_deductions",
        uniqueConstraints = {
                @UniqueConstraint(name = "idx_state_std_ded_state_year_status",
                        columnNames = {"state_code", "tax_year", "filing_status"})
        }
)
public class StateStandardDeduction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "deduction_id", nullable = false, updatable = false)
    private UUID deductionId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "state_code", referencedColumnName = "state_code", nullable = false,
            foreignKey = @ForeignKey(foreignKeyDefinition = "FOREIGN KEY (state_code) REFERENCES states(state_code) ON DELETE RESTRICT"))
    private State state;

    @Enumerated(EnumType.STRING)
    @Column(name = "filing_status", nullable = false)
    private FilingStatus filingStatus;

    @Column(name = "tax_year", nullable = false)
    private int taxYear;

    @Column(name = "amount", nullable = false)
    private BigDecimal amount;

    protected StateStandardDeduction() {
    }

    public StateStandardDeduction(State state, FilingStatus filingStatus, int taxYear, BigDecimal amount) {
        this.state = state;
        this.filingStatus = filingStatus;
        this.taxYear = taxYear;
        this.amount = amount;
    }

    public UUID getDeductionId() {
        return deductionId;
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

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
}