package com.tssc.backend.dto.response;

import java.time.LocalDateTime;

public record InstitutionResponse(String id, String name, LocalDateTime createdAt) { }
