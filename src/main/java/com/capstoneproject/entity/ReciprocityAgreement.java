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
import java.util.UUID;

@Entity
@Table(name = "reciprocity_agreements",
        uniqueConstraints = {
                @UniqueConstraint(name = "idx_reciprocity_state_pair", columnNames = {"state1_code", "state2_code"})
        }
)
public class ReciprocityAgreement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "agreement_id", nullable = false, updatable = false)
    private UUID agreementId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "state1_code", referencedColumnName = "state_code", nullable = false,
            foreignKey = @ForeignKey(foreignKeyDefinition = "FOREIGN KEY (state1_code) REFERENCES states(state_code) ON DELETE RESTRICT"))
    private State state1;

    @ManyToOne(optional = false)
    @JoinColumn(name = "state2_code", referencedColumnName = "state_code", nullable = false,
            foreignKey = @ForeignKey(foreignKeyDefinition = "FOREIGN KEY (state2_code) REFERENCES states(state_code) ON DELETE RESTRICT"))
    private State state2;

    @Enumerated(EnumType.STRING)
    @Column(name = "credit_type", nullable = false)
    private CreditType creditType;

    protected ReciprocityAgreement() {
    }

    public ReciprocityAgreement(State state1, State state2, CreditType creditType) {
        this.state1 = state1;
        this.state2 = state2;
        this.creditType = creditType;
    }

    public UUID getAgreementId() {
        return agreementId;
    }

    public State getState1() {
        return state1;
    }

    public void setState1(State state1) {
        this.state1 = state1;
    }

    public State getState2() {
        return state2;
    }

    public void setState2(State state2) {
        this.state2 = state2;
    }

    public CreditType getCreditType() {
        return creditType;
    }

    public void setCreditType(CreditType creditType) {
        this.creditType = creditType;
    }
}