package com.tssc.backend.dto.response;

import java.util.List;

public record TimetableSnapshotResponse(String institutionId, List<Section> sections, List<Course> courses,
                                        List<SectionCourse> sectionCourses, List<Faculty> faculty,
                                        List<Room> rooms, List<TimeSlot> timeSlots,
                                        List<Qualification> qualifications, List<String> electiveBlocks,
                                        Weights weights, double timeLimitSeconds) {
    public record Section(String id, int strength, Integer batchCount, String shift) { }
    public record Course(String id, int sessionsPerWeek, boolean labRequired, boolean isElective) { }
    public record SectionCourse(String sectionId, String courseId, Integer sessionsPerWeek) { }
    public record Faculty(String id, int maxWeeklyLoad) { }
    public record Room(String id, String roomType, int capacity) { }
    public record TimeSlot(String id, int dayOfWeek, int period, String shift) { }
    public record Qualification(String facultyId, String courseId) { }
    public record Weights(double gap, double spread, double load) { }
}
