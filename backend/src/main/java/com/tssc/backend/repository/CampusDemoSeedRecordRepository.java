package com.tssc.backend.repository;

import com.tssc.backend.entity.CampusDemoSeedRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CampusDemoSeedRecordRepository extends JpaRepository<CampusDemoSeedRecordEntity, String> {
    Optional<CampusDemoSeedRecordEntity> findByDatasetKeyAndEntityTypeAndNaturalKey(
            String datasetKey, String entityType, String naturalKey);
}
