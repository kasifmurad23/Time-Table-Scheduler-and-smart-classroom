package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "campus_demo_seed_records")
public class CampusDemoSeedRecordEntity extends BaseEntity {
    @Column(name = "dataset_key", nullable = false)
    private String datasetKey;

    @Column(name = "entity_type", nullable = false)
    private String entityType;

    @Column(name = "natural_key", nullable = false)
    private String naturalKey;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "entity_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String entityId;

    @Column(name = "verification_status", nullable = false)
    private String verificationStatus;

    @Column(name = "source_url")
    private String sourceUrl;

    @Column(name = "scheme_year")
    private String schemeYear;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public String getDatasetKey() { return datasetKey; }
    public void setDatasetKey(String value) { datasetKey = value; }
    public String getEntityType() { return entityType; }
    public void setEntityType(String value) { entityType = value; }
    public String getNaturalKey() { return naturalKey; }
    public void setNaturalKey(String value) { naturalKey = value; }
    public String getEntityId() { return entityId; }
    public void setEntityId(String value) { entityId = value; }
    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String value) { verificationStatus = value; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String value) { sourceUrl = value; }
    public String getSchemeYear() { return schemeYear; }
    public void setSchemeYear(String value) { schemeYear = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { createdAt = value; }
}
