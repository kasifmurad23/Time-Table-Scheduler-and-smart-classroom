package com.tssc.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "device_tokens")
public class DeviceTokenEntity extends BaseEntity {
    public DeviceTokenEntity() {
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

    @Column(name = "token")
    private String token;

    public String getToken() {
        return token;
    }

    public void setToken(String v) {
        token = v;
    }

    @Column(name = "platform")
    private String platform;

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String v) {
        platform = v;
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


