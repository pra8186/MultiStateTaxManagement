package com.capstoneproject.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "user_relationships", indexes = {
        @Index(name = "idx_user_relationships_user_email", columnList = "user_email"),
        @Index(name = "idx_user_relationships_partner_email", columnList = "partner_email")
})
public class UserRelationship {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "relationship_id", nullable = false, updatable = false)
    private UUID relationshipId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_email", referencedColumnName = "email", nullable = false,
            foreignKey = @ForeignKey(foreignKeyDefinition = "FOREIGN KEY (user_email) REFERENCES users(email) ON DELETE RESTRICT"))
    private User user;

    @ManyToOne
    @JoinColumn(name = "partner_email", referencedColumnName = "email",
            foreignKey = @ForeignKey(foreignKeyDefinition = "FOREIGN KEY (partner_email) REFERENCES users(email) ON DELETE RESTRICT"))
    private User partner;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    protected UserRelationship() {
    }

    public UserRelationship(User user, User partner) {
        this.user = user;
        this.partner = partner;
    }

    public UUID getRelationshipId() {
        return relationshipId;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public User getPartner() {
        return partner;
    }

    public void setPartner(User partner) {
        this.partner = partner;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}