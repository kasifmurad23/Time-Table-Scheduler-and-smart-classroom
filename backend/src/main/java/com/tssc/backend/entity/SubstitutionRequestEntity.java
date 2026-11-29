package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "substitution_requests")
public class SubstitutionRequestEntity extends BaseEntity {
    public SubstitutionRequestEntity() {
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

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "requester_faculty_id", length = 36, columnDefinition = "CHAR(36)")
    private String requesterFacultyId;

    public String getRequesterFacultyId() {
        return requesterFacultyId;
    }

    public void setRequesterFacultyId(String v) {
        requesterFacultyId = v;
    }

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "timetable_entry_id", length = 36, columnDefinition = "CHAR(36)")
    private String timetableEntryId;

    public String getTimetableEntryId() {
        return timetableEntryId;
    }

    public void setTimetableEntryId(String v) {
        timetableEntryId = v;
    }

    @Column(name = "reason")
    private String reason;

    public String getReason() {
        return reason;
    }

    public void setReason(String v) {
        reason = v;
    }

    @Column(name = "deadline")
    private LocalDateTime deadline;

    public LocalDateTime getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDateTime v) {
        deadline = v;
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
    @Column(name = "assigned_faculty_id", length = 36, columnDefinition = "CHAR(36)")
    private String assignedFacultyId;

    public String getAssignedFacultyId() {
        return assignedFacultyId;
    }

    public void setAssignedFacultyId(String v) {
        assignedFacultyId = v;
    }

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime v) {
        createdAt = v;
    }

    @Column(name = "lecture_date")
    private LocalDate lectureDate;

    public LocalDate getLectureDate() {
        return lectureDate;
    }

    public void setLectureDate(LocalDate v) {
        lectureDate = v;
    }

    @Column(name = "admin_intervention_required", nullable = false)
    private boolean adminInterventionRequired;

    public boolean isAdminInterventionRequired() {
        return adminInterventionRequired;
    }

    public void setAdminInterventionRequired(boolean v) {
        adminInterventionRequired = v;
    }

    @Column(name = "assigned_at")
    private LocalDateTime assignedAt;

    public LocalDateTime getAssignedAt() {
        return assignedAt;
    }

    public void setAssignedAt(LocalDateTime v) {
        assignedAt = v;
    }

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "assigned_by_user_id", length = 36, columnDefinition = "CHAR(36)")
    private String assignedByUserId;

    public String getAssignedByUserId() {
        return assignedByUserId;
    }

    public void setAssignedByUserId(String v) {
        assignedByUserId = v;
    }

    @Column(name = "assignment_source")
    private String assignmentSource;

    public String getAssignmentSource() {
        return assignmentSource;
    }

    public void setAssignmentSource(String v) {
        assignmentSource = v;
    }
}

