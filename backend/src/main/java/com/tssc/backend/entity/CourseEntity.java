package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "courses")
public class CourseEntity extends BaseEntity {
    public CourseEntity() {
    }

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "department_id", length = 36, columnDefinition = "CHAR(36)")
    private String departmentId;

    public String getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(String v) {
        departmentId = v;
    }

    @Column(name = "code")
    private String code;

    public String getCode() {
        return code;
    }

    public void setCode(String v) {
        code = v;
    }

    @Column(name = "name")
    private String name;

    public String getName() {
        return name;
    }

    public void setName(String v) {
        name = v;
    }

    @Column(name = "credits")
    private Integer credits;

    public Integer getCredits() {
        return credits;
    }

    public void setCredits(Integer v) {
        credits = v;
    }

    @Column(name = "sessions_per_week")
    private Integer sessionsPerWeek;

    public Integer getSessionsPerWeek() {
        return sessionsPerWeek;
    }

    public void setSessionsPerWeek(Integer v) {
        sessionsPerWeek = v;
    }

    @Column(name = "lab_required")
    private Boolean labRequired;

    public Boolean getLabRequired() {
        return labRequired;
    }

    public void setLabRequired(Boolean v) {
        labRequired = v;
    }

    @Column(name = "is_elective")
    private Boolean isElective;

    public Boolean getIsElective() {
        return isElective;
    }

    public void setIsElective(Boolean v) {
        isElective = v;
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


