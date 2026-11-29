package com.tssc.backend.dto.response;

import java.time.LocalDateTime;

public record SectionCourseResponse(String id, String sectionId, String courseId, Integer sessionsPerWeek,
                                    LocalDateTime createdAt) { }
