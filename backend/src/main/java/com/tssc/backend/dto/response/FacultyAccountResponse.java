package com.tssc.backend.dto.response;

public record FacultyAccountResponse(String facultyId, String facultyName, String departmentName,
                                     String officialEmail, String loginEmail, String accountId, String status,
                                     boolean enabled, boolean mustChangePassword, int accountCount) {
}
