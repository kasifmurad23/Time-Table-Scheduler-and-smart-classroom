package com.tssc.backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FacultyPasswordResetRequest(@NotBlank @Size(min = 12, max = 128) String password) {
}
