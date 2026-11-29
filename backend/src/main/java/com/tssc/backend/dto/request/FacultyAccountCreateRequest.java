package com.tssc.backend.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FacultyAccountCreateRequest(
        @NotBlank @Email String officialEmail,
        @NotBlank @Size(min = 12, max = 128) String password) {
}
