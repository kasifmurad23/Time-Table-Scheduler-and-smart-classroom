package com.tssc.backend.dto.response;

import java.time.LocalDateTime;

public record FacultyResponse(String id, String institutionId, String departmentId, String name, String email,
                              Integer maxWeeklyLoad, LocalDateTime createdAt) { }
