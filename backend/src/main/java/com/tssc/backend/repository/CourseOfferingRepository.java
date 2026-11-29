package com.tssc.backend.repository;

import com.tssc.backend.entity.CourseOfferingEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseOfferingRepository extends JpaRepository<CourseOfferingEntity, String> {
}
