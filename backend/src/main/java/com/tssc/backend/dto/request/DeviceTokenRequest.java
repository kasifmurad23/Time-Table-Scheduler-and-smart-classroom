package com.tssc.backend.dto.request;

import jakarta.validation.constraints.NotBlank;

public record DeviceTokenRequest(@NotBlank String token, @NotBlank String platform) {
}
