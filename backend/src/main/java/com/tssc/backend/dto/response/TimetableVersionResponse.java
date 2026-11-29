package com.tssc.backend.dto.response;

import java.time.LocalDateTime;
import java.util.Map;

public record TimetableVersionResponse(String id, String institutionId, String status, String createdBy,
                                       LocalDateTime createdAt, LocalDateTime publishedAt,
                                       Map<String, Object> violations) {
}
