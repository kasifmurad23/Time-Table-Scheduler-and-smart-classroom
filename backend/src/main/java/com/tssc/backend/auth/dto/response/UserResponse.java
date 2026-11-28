package com.tssc.backend.auth.dto.response;

public record UserResponse(String id, String email, String role, String facultyId, String sectionId) {
}
