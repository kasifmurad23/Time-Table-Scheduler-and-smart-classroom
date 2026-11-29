package com.tssc.backend.dto.response;

import java.time.LocalDateTime;

public record NotificationResponse(String id, String title, String body, String kind,
                                  LocalDateTime readAt, LocalDateTime createdAt) { }
