package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "timetable_entries")
public class TimetableEntryEntity extends BaseEntity {
    public TimetableEntryEntity() {
    }

    @Column(name = "version_id")
    private String versionId;

    public String getVersionId() {
        return versionId;
    }

    public void setVersionId(String v) {
        versionId = v;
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

    @Column(name = "faculty_id")
    private String facultyId;

    public String getFacultyId() {
        return facultyId;
    }

    public void setFacultyId(String v) {
        facultyId = v;
    }

    @Column(name = "room_id")
    private String roomId;

    public String getRoomId() {
        return roomId;
    }

    public void setRoomId(String v) {
        roomId = v;
    }

    @Column(name = "time_slot_id")
    private String timeSlotId;

    public String getTimeSlotId() {
        return timeSlotId;
    }

    public void setTimeSlotId(String v) {
        timeSlotId = v;
    }

    @Column(name = "batch")
    private Integer batch;

    public Integer getBatch() {
        return batch;
    }

    public void setBatch(Integer v) {
        batch = v;
    }

    @Column(name = "is_elective")
    private Boolean isElective;

    public Boolean getIsElective() {
        return isElective;
    }

    public void setIsElective(Boolean v) {
        isElective = v;
    }
}


