package com.tssc.backend.repository;

import com.tssc.backend.entity.NotificationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<NotificationEntity, String> {
 java.util.List<NotificationEntity> findByUserIdOrderByCreatedAtDesc(String userId);
}


