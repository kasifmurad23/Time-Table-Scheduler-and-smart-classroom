package com.tssc.backend.dto.request;

import jakarta.validation.constraints.NotBlank;

public record CreateSubstitutionRequest(@NotBlank String entryId, String reason) {
}
