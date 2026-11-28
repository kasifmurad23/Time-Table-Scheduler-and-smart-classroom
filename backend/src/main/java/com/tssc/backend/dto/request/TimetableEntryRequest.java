package com.tssc.backend.dto.request;

import jakarta.validation.constraints.NotBlank;

public record TimetableEntryRequest(@NotBlank String sectionId, @NotBlank String courseId, @NotBlank String facultyId,
                                    @NotBlank String roomId, @NotBlank String timeSlotId, Boolean isElective,
                                    Integer batch) {
}
