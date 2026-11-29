package com.tssc.backend.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record SectionAccessResponse(Boolean success, String error, SectionInfoResponse section,
                                    Boolean hasPublishedTimetable, List<SectionPublishedEntryResponse> entries,
                                    List<SectionTodaySubstitutionResponse> todaySubstitutions) {
    public record SectionInfoResponse(String id, String name, String code, Integer semester, Integer strength,
                                      Integer batchCount, String programName) { }
    public record SectionPublishedEntryResponse(String id, Integer batch, Boolean isElective, String courseCode,
                                                String courseName, String roomName, String roomType,
                                                String facultyName, String facultyId, int dayOfWeek, int period,
                                                LocalTime startTime, LocalTime endTime) { }
    public record SectionTodaySubstitutionResponse(String id, String entryId, String date, String status,
                                                  int period, int dayOfWeek, LocalTime startTime, LocalTime endTime,
                                                  String courseName, String courseCode, String requesterName,
                                                  String substituteName, LocalDateTime deadline) { }
}
