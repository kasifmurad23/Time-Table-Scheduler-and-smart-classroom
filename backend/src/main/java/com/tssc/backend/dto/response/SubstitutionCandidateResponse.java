package com.tssc.backend.dto.response;

import java.time.LocalDateTime;

public record SubstitutionCandidateResponse(String facultyId, String facultyName, int priority,
                                            String response, String respondedAt, boolean currentlyEligible,
                                            Integer weeklyLoad) { }
