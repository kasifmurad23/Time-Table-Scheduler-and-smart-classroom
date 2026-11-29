package com.tssc.backend.dto.response;

import java.time.LocalDateTime;

public record SubstitutionCreateResponse(String id, String status, LocalDateTime deadline) { }
