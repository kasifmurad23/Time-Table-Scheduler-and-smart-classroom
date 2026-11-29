package com.tssc.backend.dto.response;

import java.time.LocalTime;

public record CoveringSubstitutionResponse(String timetableEntryId, String entryId, String sectionId,
                                           String courseId, String timeSlotId, String courseCode,
                                           String courseName, String roomName, String sectionName,
                                           Boolean isElective, Integer batch, int dayOfWeek, int period,
                                           LocalTime startsAt, LocalTime endsAt, String id,
                                           String requesterName) { }
