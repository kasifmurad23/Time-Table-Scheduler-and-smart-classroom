package com.tssc.backend.repository;

import com.tssc.backend.entity.DeviceTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeviceTokenRepository extends JpaRepository<DeviceTokenEntity, String> {
 java.util.Optional<DeviceTokenEntity> findByUserIdAndToken(String userId,String token);
 java.util.Optional<DeviceTokenEntity> findByIdAndUserId(String id,String userId);
}


