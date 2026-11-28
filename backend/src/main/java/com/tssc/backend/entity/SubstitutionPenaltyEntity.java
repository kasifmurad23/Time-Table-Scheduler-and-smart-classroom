package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "substitution_penalties")
public class SubstitutionPenaltyEntity extends BaseEntity {
    public SubstitutionPenaltyEntity() {
    }

    @Column(name = "institution_id")
    private String institutionId;

    public String getInstitutionId() {
        return institutionId;
    }

    public void setInstitutionId(String v) {
        institutionId = v;
    }

    @Column(name = "faculty_id")
    private String facultyId;

    public String getFacultyId() {
        return facultyId;
    }

    public void setFacultyId(String v) {
        facultyId = v;
    }

    @Column(name = "request_id")
    private String requestId;

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String v) {
        requestId = v;
    }

    @Column(name = "reason")
    private String reason;

    public String getReason() {
        return reason;
    }

    public void setReason(String v) {
        reason = v;
    }

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime v) {
        createdAt = v;
    }
}


