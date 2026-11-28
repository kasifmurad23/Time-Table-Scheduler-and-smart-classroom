package com.tssc.backend.entity;

import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "faculty_qualifications", uniqueConstraints = @UniqueConstraint(columnNames = {"faculty_id", "course_id"}))
public class FacultyQualificationEntity {
    @Id
    @Column(length = 36)
    private String id = UUID.randomUUID().toString();
    @Column(name = "faculty_id", nullable = false, length = 36)
    private String facultyId;
    @Column(name = "course_id", nullable = false, length = 36)
    private String courseId;

    public FacultyQualificationEntity() {
    }

    public String getId() {
        return id;
    }

    public String getFacultyId() {
        return facultyId;
    }

    public String getCourseId() {
        return courseId;
    }

    public void setFacultyId(String v) {
        facultyId = v;
    }

    public void setCourseId(String v) {
        courseId = v;
    }
}
