package com.tssc.backend.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ForceSubstitutionAssignmentRequest(@NotBlank String facultyId) {
}
