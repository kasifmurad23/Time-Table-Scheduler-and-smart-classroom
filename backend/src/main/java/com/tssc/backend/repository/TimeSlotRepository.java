package com.tssc.backend.repository;

import com.tssc.backend.entity.TimeSlotEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TimeSlotRepository extends JpaRepository<TimeSlotEntity, String> {
}



