package com.tssc.backend.dto.response;

import java.time.LocalDate;

public record MySubstitutionResponse(String id, String timetableEntryId, String status,
                                     String assignedFacultyId, String assignedName, LocalDate lectureDate) { }
