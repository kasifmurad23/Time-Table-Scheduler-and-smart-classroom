package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "substitution_candidates")
public class SubstitutionCandidateEntity extends BaseEntity {
    public SubstitutionCandidateEntity() {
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

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "faculty_id", length = 36, columnDefinition = "CHAR(36)")
    private String facultyId;

    public String getFacultyId() {
        return facultyId;
    }

    public void setFacultyId(String v) {
        facultyId = v;
    }

    @Column(name = "priority")
    private Integer priority;

    public Integer getPriority() {
        return priority;
    }

    public void setPriority(Integer v) {
        priority = v;
    }

    @Column(name = "response")
    private String response;

    public String getResponse() {
        return response;
    }

    public void setResponse(String v) {
        response = v;
    }

    @Column(name = "responded_at")
    private LocalDateTime respondedAt;

    public LocalDateTime getRespondedAt() {
        return respondedAt;
    }

    public void setRespondedAt(LocalDateTime v) {
        respondedAt = v;
    }
}


