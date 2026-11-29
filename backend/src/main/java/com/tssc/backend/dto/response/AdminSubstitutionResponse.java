package com.tssc.backend.dto.response;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record AdminSubstitutionResponse(String timetableEntryId, String entryId, String sectionId,
                                        String courseId, String timeSlotId, String courseCode,
                                        String courseName, String roomName, String sectionName,
                                        Boolean isElective, Integer batch, Integer dayOfWeek, Integer period,
                                        LocalTime startsAt, LocalTime endsAt, String id, LocalDateTime createdAt,
                                        String status, String reason, LocalDateTime deadline,
                                        String requesterName, String requesterEmail, String assignedName,
                                        List<SubstitutionCandidateResponse> candidates, LocalDate lectureDate,
                                        LocalDateTime assignedAt, String assignmentSource) { }
