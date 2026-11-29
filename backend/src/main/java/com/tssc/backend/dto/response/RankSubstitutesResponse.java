package com.tssc.backend.dto.response;

import java.util.List;

public record RankSubstitutesResponse(List<RankedCandidateResponse> candidates) {
}
