package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "users")
public class AppUser {
    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 36, columnDefinition = "CHAR(36)")
    private String id = UUID.randomUUID().toString();
    @Column(nullable = false, unique = true)
    private String email;
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;
    @Column(nullable = false)
    private String role;
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "faculty_id", length = 36, columnDefinition = "CHAR(36)")
    private String facultyId;
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "section_id", length = 36, columnDefinition = "CHAR(36)")
    private String sectionId;
    @Column(nullable = false)
    private boolean enabled = true;
    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword;
    @Column(name = "temporary_password_used", nullable = false)
    private boolean temporaryPasswordUsed;
    @Column(name = "auth_version", nullable = false)
    private int authVersion;
    @Column(name = "credential_delivery_pending", nullable = false)
    private boolean credentialDeliveryPending;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    protected AppUser() {
    }

    public AppUser(String email, String passwordHash, String role) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public String getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getRole() {
        return role;
    }

    public String getFacultyId() {
        return facultyId;
    }

    public String getSectionId() {
        return sectionId;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }

    public boolean isTemporaryPasswordUsed() {
        return temporaryPasswordUsed;
    }

    public int getAuthVersion() {
        return authVersion;
    }

    public boolean isCredentialDeliveryPending() {
        return credentialDeliveryPending;
    }

    public void setFacultyId(String value) {
        facultyId = value;
    }

    public void setSectionId(String value) {
        sectionId = value;
    }

    public void setEnabled(boolean value) {
        enabled = value;
    }

    public void setMustChangePassword(boolean value) {
        mustChangePassword = value;
    }

    public void setTemporaryPasswordUsed(boolean value) {
        temporaryPasswordUsed = value;
    }

    public void setCredentialDeliveryPending(boolean value) {
        credentialDeliveryPending = value;
    }

    public void setPasswordHash(String value) {
        passwordHash = value;
    }

    public void invalidateSessions() {
        authVersion++;
    }
}
