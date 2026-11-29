package com.tssc.backend.dto.response;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;

public record SubstitutionInboxResponse(String timetableEntryId, String entryId, String sectionId,
                                        String courseId, String timeSlotId, String courseCode,
                                        String courseName, String roomName, String sectionName,
                                        Boolean isElective, Integer batch, int dayOfWeek, int period,
                                        LocalTime startsAt, LocalTime endsAt, String candidateId,
                                        String requestId, int priority, LocalDateTime deadline,
                                        String requesterName, LocalDate lectureDate, String reason) { }
