package com.tssc.backend.dto.response;

import java.util.List;

public record ResolveSubstitutesResponse(String winnerFacultyId, boolean shouldResolve,
                                         List<PenaltyResponse> penalties) {
}
