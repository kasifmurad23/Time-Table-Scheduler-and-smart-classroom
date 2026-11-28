package com.tssc.backend.repository;

import com.tssc.backend.entity.SubstitutionRequestEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubstitutionRequestRepository extends JpaRepository<SubstitutionRequestEntity, String> {
    java.util.List<SubstitutionRequestEntity> findByCreatedAtBetween(java.time.LocalDateTime from, java.time.LocalDateTime to);

    java.util.List<SubstitutionRequestEntity> findByRequesterFacultyIdOrderByCreatedAtDesc(String facultyId);

    java.util.List<SubstitutionRequestEntity> findByAssignedFacultyIdAndStatus(String facultyId, String status);

    java.util.List<SubstitutionRequestEntity> findByStatus(String status);

    java.util.Optional<SubstitutionRequestEntity> findFirstByTimetableEntryIdAndStatus(String entryId, String status);
}


