package com.tssc.backend.dto.response;

import java.time.LocalDateTime;

public record CourseResponse(String id, String departmentId, String code, String name, Integer credits,
                             Integer sessionsPerWeek, Boolean labRequired, Boolean isElective,
                             LocalDateTime createdAt) { }
