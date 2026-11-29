package com.tssc.backend.dto.response;

import java.time.LocalTime;

public record TimetableEntryDetailsResponse(String id, String versionId, String sectionId, String courseId,
                                            String facultyId, String roomId, String timeSlotId, Integer batch,
                                            Boolean isElective, SectionLabel sections, CourseLabel courses,
                                            FacultyLabel faculty, RoomLabel rooms, TimeSlotLabel timeSlots) {
    public record SectionLabel(String id, String name, Integer semester) { }
    public record CourseLabel(String id, String code, String name) { }
    public record FacultyLabel(String id, String name, String email) { }
    public record RoomLabel(String id, String name, String roomType) { }
    public record TimeSlotLabel(String id, int dayOfWeek, int period, LocalTime startsAt, LocalTime endsAt) { }
}
