package com.tssc.backend.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record RoomResponse(String id, String institutionId, String name, String roomType, Integer capacity,
                           List<String> equipmentTags, LocalDateTime createdAt) { }
