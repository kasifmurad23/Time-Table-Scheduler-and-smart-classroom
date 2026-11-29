package com.tssc.backend.dto.response;

import java.util.Map;

public record SchedulingConstraintResponse(String id, String institutionId, String key, Map<String, Object> value,
                                           String kind) { }
