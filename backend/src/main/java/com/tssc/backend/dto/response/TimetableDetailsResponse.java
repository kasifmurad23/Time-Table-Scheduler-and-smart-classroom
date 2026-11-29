package com.tssc.backend.dto.response;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record TimetableDetailsResponse(String id, String institutionId, String status, String createdBy,
                                       LocalDateTime createdAt, LocalDateTime publishedAt,
                                       Map<String, Object> violations, List<TimetableEntryDetailsResponse> entries) {
}
