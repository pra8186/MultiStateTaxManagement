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
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "tax_profiles",
        uniqueConstraints = {
                @UniqueConstraint(name = "idx_tax_profiles_user_year", columnNames = {"user_id", "tax_year"})
        },
        indexes = {
                @Index(name = "idx_tax_profiles_user", columnList = "user_id"),
                @Index(name = "idx_tax_profiles_year", columnList = "tax_year")
        }
)
public class TaxProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "profile_id", nullable = false, updatable = false)
    private UUID profileId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false,
            foreignKey = @ForeignKey(foreignKeyDefinition = "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE RESTRICT"))
    private User user;

    @ManyToOne(optional = false)
    @JoinColumn(name = "home_state_code", referencedColumnName = "state_code", nullable = false,
            foreignKey = @ForeignKey(foreignKeyDefinition = "FOREIGN KEY (home_state_code) REFERENCES states(state_code) ON DELETE RESTRICT"))
    private State homeState;

    @Column(name = "tax_year", nullable = false)
    private int taxYear;

    @Column(name = "dependent_count")
    private Integer dependentCount = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "filing_status", nullable = false)
    private FilingStatus filingStatus;

    @Column(name = "is_editable", nullable = false)
    private boolean isEditable = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    protected TaxProfile() {
    }

    public TaxProfile(User user, State homeState, int taxYear, FilingStatus filingStatus) {
        this.user = user;
        this.homeState = homeState;
        this.taxYear = taxYear;
        this.filingStatus = filingStatus;
    }

    public UUID getProfileId() {
        return profileId;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public State getHomeState() {
        return homeState;
    }

    public void setHomeState(State homeState) {
        this.homeState = homeState;
    }

    public int getTaxYear() {
        return taxYear;
    }

    public void setTaxYear(int taxYear) {
        this.taxYear = taxYear;
    }

    public Integer getDependentCount() {
        return dependentCount;
    }

    public void setDependentCount(Integer dependentCount) {
        this.dependentCount = dependentCount;
    }

    public FilingStatus getFilingStatus() {
        return filingStatus;
    }

    public void setFilingStatus(FilingStatus filingStatus) {
        this.filingStatus = filingStatus;
    }

    public boolean isEditable() {
        return isEditable;
    }

    public void setEditable(boolean editable) {
        this.isEditable = editable;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}