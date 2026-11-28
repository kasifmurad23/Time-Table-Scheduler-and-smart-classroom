package com.tssc.backend.repository;

import com.tssc.backend.entity.TimetableVersionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TimetableVersionRepository extends JpaRepository<TimetableVersionEntity, String> {
    java.util.List<TimetableVersionEntity> findByStatusOrderByCreatedAtDesc(String status);

    java.util.List<TimetableVersionEntity> findByInstitutionIdAndStatus(String institutionId, String status);
}


