package com.tssc.backend.dto.request;

import jakarta.validation.constraints.NotBlank;

import java.util.Map;

public record CreateTimetableVersionRequest(@NotBlank String institutionId, Map<String, Object> violations) {
}
