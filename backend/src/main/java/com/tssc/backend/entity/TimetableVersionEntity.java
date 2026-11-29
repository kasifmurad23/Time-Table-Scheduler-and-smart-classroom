package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Map;

@Entity
@Table(name = "timetable_versions")
public class TimetableVersionEntity extends BaseEntity {
    public TimetableVersionEntity() {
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

    @Column(name = "status")
    private String status;

    public String getStatus() {
        return status;
    }

    public void setStatus(String v) {
        status = v;
    }

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "created_by", length = 36, columnDefinition = "CHAR(36)")
    private String createdBy;

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String v) {
        createdBy = v;
    }

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime v) {
        createdAt = v;
    }

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    public LocalDateTime getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(LocalDateTime v) {
        publishedAt = v;
    }

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "violations", columnDefinition = "json")
    private Map<String, Object> violations;

    public Map<String, Object> getViolations() {
        return violations;
    }

    public void setViolations(Map<String, Object> v) {
        violations = v;
    }
}


