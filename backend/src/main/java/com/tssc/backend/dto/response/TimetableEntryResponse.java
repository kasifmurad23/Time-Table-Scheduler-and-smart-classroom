package com.tssc.backend.dto.response;

public record TimetableEntryResponse(String sectionId, String courseId, String facultyId, String roomId,
                                     String timeSlotId, boolean isElective, Integer batch) {
}
