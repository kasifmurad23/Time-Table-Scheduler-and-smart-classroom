package com.tssc.backend.dto.response;

public record FacultyAccountActionResponse(String facultyId, String loginEmail, String status,
                                           String password, String message) {
}
