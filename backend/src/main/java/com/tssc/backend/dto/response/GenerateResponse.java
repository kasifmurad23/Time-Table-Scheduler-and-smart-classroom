package com.tssc.backend.dto.response;

import java.util.List;
import java.util.Map;

public record GenerateResponse(String status, String message, List<TimetableEntryResponse> entries,
                               Map<String, Object> violations, List<String> causes, String versionId) {
    public static GenerateResponse infeasible(String message, List<String> causes) {
        return new GenerateResponse("infeasible", message, List.of(), Map.of(), causes, null);
    }

    public static GenerateResponse missingInput(String message, String cause) {
        return new GenerateResponse("missing_input", message, List.of(), Map.of(), List.of(cause), null);
    }

    public static GenerateResponse solverError(String message) {
        return new GenerateResponse("solver_error", message, List.of(), Map.of(), List.of(), null);
    }

    public static GenerateResponse persistenceError(String message) {
        return new GenerateResponse("persistence_error", message, List.of(), Map.of(), List.of(), null);
    }

    public static GenerateResponse success(List<TimetableEntryResponse> entries, Map<String, Object> violations) {
        return new GenerateResponse("ok", null, entries, violations, List.of(), null);
    }

    public GenerateResponse persisted(String id) {
        return new GenerateResponse(status, message, entries, violations, causes, id);
    }
}
