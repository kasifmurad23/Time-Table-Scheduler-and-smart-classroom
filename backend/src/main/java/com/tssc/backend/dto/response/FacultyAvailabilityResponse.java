package com.tssc.backend.dto.response;

public record FacultyAvailabilityResponse(String facultyId, String name, String departmentName,
                                          int priority, int weeklyLoad) {
}
