package com.tssc.backend.dto.response;

import java.time.LocalDateTime;

public record ProgramResponse(String id, String departmentId, String name, LocalDateTime createdAt) { }
