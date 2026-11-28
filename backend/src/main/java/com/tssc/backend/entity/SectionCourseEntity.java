package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "section_courses")
public class SectionCourseEntity extends BaseEntity {
    public SectionCourseEntity() {
    }

    @Column(name = "section_id")
    private String sectionId;

    public String getSectionId() {
        return sectionId;
    }

    public void setSectionId(String v) {
        sectionId = v;
    }

    @Column(name = "course_id")
    private String courseId;

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String v) {
        courseId = v;
    }

    @Column(name = "sessions_per_week")
    private Integer sessionsPerWeek;

    public Integer getSessionsPerWeek() {
        return sessionsPerWeek;
    }

    public void setSessionsPerWeek(Integer v) {
        sessionsPerWeek = v;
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


