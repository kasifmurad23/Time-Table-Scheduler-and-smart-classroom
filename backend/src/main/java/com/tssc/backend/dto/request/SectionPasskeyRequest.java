package com.tssc.backend.dto.request;

import jakarta.validation.constraints.NotBlank;

public record SectionPasskeyRequest(@NotBlank String code, @NotBlank String passkey) {
}
