package com.tssc.backend.dto.request;

import jakarta.validation.constraints.NotEmpty;

import java.util.Map;

public record AdminEntityRequest(@NotEmpty Map<String, Object> fields) {
}
