package com.tssc.backend.auth.dto.request;

import jakarta.validation.constraints.NotBlank;

public record SectionPasskeyRequest(@NotBlank String code, @NotBlank String passkey) {
}
