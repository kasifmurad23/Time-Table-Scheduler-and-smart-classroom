package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "sections")
public class SectionEntity extends BaseEntity {
    public SectionEntity() {
    }

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "program_id", length = 36, columnDefinition = "CHAR(36)")
    private String programId;

    public String getProgramId() {
        return programId;
    }

    public void setProgramId(String v) {
        programId = v;
    }

    @Column(name = "name")
    private String name;

    public String getName() {
        return name;
    }

    public void setName(String v) {
        name = v;
    }

    @Column(name = "code")
    private String code;

    public String getCode() {
        return code;
    }

    public void setCode(String v) {
        code = v;
    }

    @Column(name = "passkey_hash")
    private String passkeyHash;

    public String getPasskeyHash() {
        return passkeyHash;
    }

    public void setPasskeyHash(String v) {
        passkeyHash = v;
    }

    @Column(name = "semester")
    private Integer semester;

    public Integer getSemester() {
        return semester;
    }

    public void setSemester(Integer v) {
        semester = v;
    }

    @Column(name = "strength")
    private Integer strength;

    public Integer getStrength() {
        return strength;
    }

    public void setStrength(Integer v) {
        strength = v;
    }

    @Column(name = "batch_count")
    private Integer batchCount;

    public Integer getBatchCount() {
        return batchCount;
    }

    public void setBatchCount(Integer v) {
        batchCount = v;
    }

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "student_batch_id", length = 36, columnDefinition = "CHAR(36)")
    private String studentBatchId;

    public String getStudentBatchId() {
        return studentBatchId;
    }

    public void setStudentBatchId(String value) {
        studentBatchId = value;
    }

    @Column(name = "shift", nullable = false)
    private String shift = "FIRST";

    public String getShift() {
        return shift;
    }

    public void setShift(String value) {
        shift = value;
    }

    @Column(name = "access_active", nullable = false)
    private boolean accessActive = true;

    public boolean isAccessActive() {
        return accessActive;
    }

    public void setAccessActive(boolean v) {
        accessActive = v;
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
