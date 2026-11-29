package com.tssc.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreateSubstitutionRequest(@NotBlank String entryId, @NotNull LocalDate lectureDate, String reason) {
}
