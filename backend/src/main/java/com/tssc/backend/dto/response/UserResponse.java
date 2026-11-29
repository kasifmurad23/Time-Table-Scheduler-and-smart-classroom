package com.tssc.backend.dto.response;

public record UserResponse(String id, String email, String role, String facultyId, String sectionId,
                           boolean mustChangePassword) {
}
