package com.tssc.backend.dto.response;

import java.time.LocalDateTime;

public record DepartmentResponse(String id, String institutionId, String name, LocalDateTime createdAt) { }
