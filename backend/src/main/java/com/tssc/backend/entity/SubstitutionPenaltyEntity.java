package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "substitution_penalties")
public class SubstitutionPenaltyEntity extends BaseEntity {
    public SubstitutionPenaltyEntity() {
    }

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "institution_id", length = 36, columnDefinition = "CHAR(36)")
    private String institutionId;

    public String getInstitutionId() {
        return institutionId;
    }

    public void setInstitutionId(String v) {
        institutionId = v;
    }

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "faculty_id", length = 36, columnDefinition = "CHAR(36)")
    private String facultyId;

    public String getFacultyId() {
        return facultyId;
    }

    public void setFacultyId(String v) {
        facultyId = v;
    }

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "request_id", length = 36, columnDefinition = "CHAR(36)")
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


