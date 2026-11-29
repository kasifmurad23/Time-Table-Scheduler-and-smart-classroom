package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "timetable_entries")
public class TimetableEntryEntity extends BaseEntity {
    public TimetableEntryEntity() {
    }

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "version_id", length = 36, columnDefinition = "CHAR(36)")
    private String versionId;

    public String getVersionId() {
        return versionId;
    }

    public void setVersionId(String v) {
        versionId = v;
    }

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "section_id", length = 36, columnDefinition = "CHAR(36)")
    private String sectionId;

    public String getSectionId() {
        return sectionId;
    }

    public void setSectionId(String v) {
        sectionId = v;
    }

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "course_id", length = 36, columnDefinition = "CHAR(36)")
    private String courseId;

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String v) {
        courseId = v;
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

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "room_id", length = 36, columnDefinition = "CHAR(36)")
    private String roomId;

    public String getRoomId() {
        return roomId;
    }

    public void setRoomId(String v) {
        roomId = v;
    }

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "time_slot_id", length = 36, columnDefinition = "CHAR(36)")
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


