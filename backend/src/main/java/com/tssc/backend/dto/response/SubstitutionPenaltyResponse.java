package com.tssc.backend.dto.response;

import java.time.LocalDateTime;

public record SubstitutionPenaltyResponse(String id, LocalDateTime createdAt, String reason,
                                          String facultyName, String courseCode) { }
