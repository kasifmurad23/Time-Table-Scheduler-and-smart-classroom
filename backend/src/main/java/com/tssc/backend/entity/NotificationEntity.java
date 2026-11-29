package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
public class NotificationEntity extends BaseEntity {
    public NotificationEntity() {
    }

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "user_id", length = 36, columnDefinition = "CHAR(36)")
    private String userId;

    public String getUserId() {
        return userId;
    }

    public void setUserId(String v) {
        userId = v;
    }

    @Column(name = "title")
    private String title;

    public String getTitle() {
        return title;
    }

    public void setTitle(String v) {
        title = v;
    }

    @Column(name = "body")
    private String body;

    public String getBody() {
        return body;
    }

    public void setBody(String v) {
        body = v;
    }

    @Column(name = "kind")
    private String kind;

    public String getKind() {
        return kind;
    }

    public void setKind(String v) {
        kind = v;
    }

    @Column(name = "read_at")
    private LocalDateTime readAt;

    public LocalDateTime getReadAt() {
        return readAt;
    }

    public void setReadAt(LocalDateTime v) {
        readAt = v;
    }

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime v) {
        createdAt = v;
    }
}


