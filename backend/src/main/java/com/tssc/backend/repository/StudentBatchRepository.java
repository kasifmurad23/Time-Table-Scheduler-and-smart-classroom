package com.tssc.backend.repository;

import com.tssc.backend.entity.StudentBatchEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentBatchRepository extends JpaRepository<StudentBatchEntity, String> {
}
