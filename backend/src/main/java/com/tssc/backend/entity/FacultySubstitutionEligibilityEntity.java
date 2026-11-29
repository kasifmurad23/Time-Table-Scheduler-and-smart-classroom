package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "faculty_substitution_eligibility",
        uniqueConstraints = @UniqueConstraint(columnNames = {"faculty_id", "course_id"}))
public class FacultySubstitutionEligibilityEntity extends BaseEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "faculty_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String facultyId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "course_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String courseId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public String getFacultyId() {
        return facultyId;
    }

    public void setFacultyId(String facultyId) {
        this.facultyId = facultyId;
    }

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String courseId) {
        this.courseId = courseId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
