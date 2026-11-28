package com.tssc.backend.service;

import com.tssc.backend.entity.DeviceTokenEntity;
import com.tssc.backend.entity.NotificationEntity;
import com.tssc.backend.repository.DeviceTokenRepository;
import com.tssc.backend.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@Service
public class NotificationService {
    private final NotificationRepository notifications;
    private final DeviceTokenRepository devices;

    public NotificationService(NotificationRepository n, DeviceTokenRepository d) {
        notifications = n;
        devices = d;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> list(String userId) {
        return notifications.findByUserIdOrderByCreatedAtDesc(userId).stream().map(n -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", n.getId());
            m.put("title", n.getTitle());
            m.put("body", n.getBody());
            m.put("kind", n.getKind());
            m.put("read_at", n.getReadAt());
            m.put("created_at", n.getCreatedAt());
            return m;
        }).toList();
    }

    @Transactional
    public void markRead(String userId, String id) {
        NotificationEntity n = notifications.findById(id).orElseThrow(() -> new NoSuchElementException("Notification not found"));
        if (!userId.equals(n.getUserId()))
            throw new org.springframework.security.access.AccessDeniedException("Notification does not belong to this user");
        n.setReadAt(LocalDateTime.now());
        notifications.save(n);
    }

    @Transactional
    public Map<String, Object> addDevice(String userId, String token, String platform) {
        DeviceTokenEntity e = devices.findByUserIdAndToken(userId, token).orElseGet(DeviceTokenEntity::new);
        e.setUserId(userId);
        e.setToken(token);
        e.setPlatform(platform);
        e.setCreatedAt(LocalDateTime.now());
        e = devices.save(e);
        return Map.of("id", e.getId(), "platform", e.getPlatform());
    }

    @Transactional
    public void removeDevice(String userId, String id) {
        DeviceTokenEntity e = devices.findByIdAndUserId(id, userId).orElseThrow(() -> new NoSuchElementException("Device token not found"));
        devices.delete(e);
    }
}
