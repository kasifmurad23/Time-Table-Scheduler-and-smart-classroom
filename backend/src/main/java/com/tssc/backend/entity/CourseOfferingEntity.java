package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "course_offerings")
public class CourseOfferingEntity extends BaseEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "academic_scheme_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String academicSchemeId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "course_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private String courseId;

    @Column(name = "semester", nullable = false)
    private Integer semester;

    @Column(name = "course_category")
    private String courseCategory;

    @Column(name = "credits")
    private Integer credits;

    @Column(name = "lecture_hours")
    private Integer lectureHours;

    @Column(name = "tutorial_hours")
    private Integer tutorialHours;

    @Column(name = "practical_hours")
    private Integer practicalHours;

    @Column(name = "weekly_sessions")
    private Integer weeklySessions;

    @Column(name = "delivery_type")
    private String deliveryType;

    @Column(name = "lab_required")
    private Boolean labRequired;

    @Column(name = "source_url")
    private String sourceUrl;

    @Column(name = "verification_status", nullable = false)
    private String verificationStatus;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public String getAcademicSchemeId() { return academicSchemeId; }
    public void setAcademicSchemeId(String value) { academicSchemeId = value; }
    public String getCourseId() { return courseId; }
    public void setCourseId(String value) { courseId = value; }
    public Integer getSemester() { return semester; }
    public void setSemester(Integer value) { semester = value; }
    public String getCourseCategory() { return courseCategory; }
    public void setCourseCategory(String value) { courseCategory = value; }
    public Integer getCredits() { return credits; }
    public void setCredits(Integer value) { credits = value; }
    public Integer getLectureHours() { return lectureHours; }
    public void setLectureHours(Integer value) { lectureHours = value; }
    public Integer getTutorialHours() { return tutorialHours; }
    public void setTutorialHours(Integer value) { tutorialHours = value; }
    public Integer getPracticalHours() { return practicalHours; }
    public void setPracticalHours(Integer value) { practicalHours = value; }
    public Integer getWeeklySessions() { return weeklySessions; }
    public void setWeeklySessions(Integer value) { weeklySessions = value; }
    public String getDeliveryType() { return deliveryType; }
    public void setDeliveryType(String value) { deliveryType = value; }
    public Boolean getLabRequired() { return labRequired; }
    public void setLabRequired(Boolean value) { labRequired = value; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String value) { sourceUrl = value; }
    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String value) { verificationStatus = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { createdAt = value; }
}
