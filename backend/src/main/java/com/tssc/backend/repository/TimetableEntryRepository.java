package com.tssc.backend.repository;

import com.tssc.backend.entity.TimetableEntryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TimetableEntryRepository extends JpaRepository<TimetableEntryEntity, String> {
    java.util.List<TimetableEntryEntity> findByVersionId(String versionId);

    java.util.List<TimetableEntryEntity> findByVersionIdAndSectionId(String versionId, String sectionId);
}


