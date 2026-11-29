package com.tssc.backend.dto.request;

import java.util.List;

public record QualificationUpdateRequest(List<String> courseIds) {
}
