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
@Table(name = "state_tax_rules",
        uniqueConstraints = {
                @UniqueConstraint(name = "idx_state_tax_rules_state_year", columnNames = {"state_code", "tax_year"})
        }
)
public class StateTaxRule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "rule_id", nullable = false, updatable = false)
    private UUID ruleId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "state_code", referencedColumnName = "state_code", nullable = false,
            foreignKey = @ForeignKey(foreignKeyDefinition = "FOREIGN KEY (state_code) REFERENCES states(state_code) ON DELETE RESTRICT"))
    private State state;

    @Column(name = "tax_year", nullable = false)
    private int taxYear;

    @Enumerated(EnumType.STRING)
    @Column(name = "bracket_type", nullable = false)
    private BracketType bracketType;

    @Column(name = "filing_threshold_days")
    private Integer filingThresholdDays;

    @Column(name = "dependent_exemption", nullable = false, columnDefinition = "DECIMAL DEFAULT 0")
    private BigDecimal dependentExemption = BigDecimal.ZERO;

    protected StateTaxRule() {
    }

    public StateTaxRule(State state, int taxYear, BracketType bracketType, BigDecimal dependentExemption) {
        this.state = state;
        this.taxYear = taxYear;
        this.bracketType = bracketType;
        this.dependentExemption = dependentExemption;
    }

    public UUID getRuleId() {
        return ruleId;
    }

    public State getState() {
        return state;
    }

    public void setState(State state) {
        this.state = state;
    }

    public int getTaxYear() {
        return taxYear;
    }

    public void setTaxYear(int taxYear) {
        this.taxYear = taxYear;
    }

    public BracketType getBracketType() {
        return bracketType;
    }

    public void setBracketType(BracketType bracketType) {
        this.bracketType = bracketType;
    }

    public Integer getFilingThresholdDays() {
        return filingThresholdDays;
    }

    public void setFilingThresholdDays(Integer filingThresholdDays) {
        this.filingThresholdDays = filingThresholdDays;
    }

    public BigDecimal getDependentExemption() {
        return dependentExemption;
    }

    public void setDependentExemption(BigDecimal dependentExemption) {
        this.dependentExemption = dependentExemption;
    }
}