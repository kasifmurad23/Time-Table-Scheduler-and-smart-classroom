package com.tssc.backend.dto.response;

import java.time.LocalTime;

public record TimeSlotResponse(String id, String institutionId, Integer dayOfWeek, Integer period,
                               LocalTime startsAt, LocalTime endsAt) { }
