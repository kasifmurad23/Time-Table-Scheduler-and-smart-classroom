package com.tssc.backend.dto.response;

import java.time.LocalDateTime;

public record SectionResponse(String id, String programId, String name, String code, Integer semester,
                              Integer strength, Integer batchCount, LocalDateTime createdAt) { }
