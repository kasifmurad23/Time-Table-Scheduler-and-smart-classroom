package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "academic_schemes")
public class AcademicSchemeEntity extends BaseEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "program_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String programId;

    @Column(name = "scheme_year", nullable = false)
    private String schemeYear;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "source_url")
    private String sourceUrl;

    @Column(name = "verification_status", nullable = false)
    private String verificationStatus;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public String getProgramId() { return programId; }
    public void setProgramId(String value) { programId = value; }
    public String getSchemeYear() { return schemeYear; }
    public void setSchemeYear(String value) { schemeYear = value; }
    public String getTitle() { return title; }
    public void setTitle(String value) { title = value; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String value) { sourceUrl = value; }
    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String value) { verificationStatus = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { createdAt = value; }
}
