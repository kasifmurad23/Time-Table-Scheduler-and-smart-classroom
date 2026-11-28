package com.tssc.backend.dto.request;

import jakarta.validation.constraints.Pattern;

public record CandidateResponseRequest(@Pattern(regexp = "accepted|rejected") String response) {
}
