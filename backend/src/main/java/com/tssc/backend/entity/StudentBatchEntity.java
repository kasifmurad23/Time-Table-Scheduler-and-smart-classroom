package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "student_batches")
public class StudentBatchEntity extends BaseEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "academic_scheme_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String academicSchemeId;

    @Column(name = "admission_year", nullable = false)
    private Integer admissionYear;

    @Column(name = "label", nullable = false)
    private String label;

    @Column(name = "source_url")
    private String sourceUrl;

    @Column(name = "verification_status", nullable = false)
    private String verificationStatus;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public String getAcademicSchemeId() { return academicSchemeId; }
    public void setAcademicSchemeId(String value) { academicSchemeId = value; }
    public Integer getAdmissionYear() { return admissionYear; }
    public void setAdmissionYear(Integer value) { admissionYear = value; }
    public String getLabel() { return label; }
    public void setLabel(String value) { label = value; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String value) { sourceUrl = value; }
    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String value) { verificationStatus = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { createdAt = value; }
}
