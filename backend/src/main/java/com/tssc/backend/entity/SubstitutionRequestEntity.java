package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "substitution_requests")
public class SubstitutionRequestEntity extends BaseEntity {
    public SubstitutionRequestEntity() {
    }

    @Column(name = "institution_id")
    private String institutionId;

    public String getInstitutionId() {
        return institutionId;
    }

    public void setInstitutionId(String v) {
        institutionId = v;
    }

    @Column(name = "requester_faculty_id")
    private String requesterFacultyId;

    public String getRequesterFacultyId() {
        return requesterFacultyId;
    }

    public void setRequesterFacultyId(String v) {
        requesterFacultyId = v;
    }

    @Column(name = "timetable_entry_id")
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

    @Column(name = "assigned_faculty_id")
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
}


