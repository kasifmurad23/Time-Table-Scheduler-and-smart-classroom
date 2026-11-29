package com.tssc.backend.repository;

import com.tssc.backend.entity.SubstitutionRequestEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SubstitutionRequestRepository extends JpaRepository<SubstitutionRequestEntity, String> {
    java.util.List<SubstitutionRequestEntity> findByCreatedAtBetween(java.time.LocalDateTime from, java.time.LocalDateTime to);

    java.util.List<SubstitutionRequestEntity> findByRequesterFacultyIdOrderByCreatedAtDesc(String facultyId);

    java.util.List<SubstitutionRequestEntity> findByAssignedFacultyIdAndStatus(String facultyId, String status);

    java.util.List<SubstitutionRequestEntity> findByStatus(String status);

    java.util.Optional<SubstitutionRequestEntity> findFirstByTimetableEntryIdAndStatus(String entryId, String status);

    java.util.List<SubstitutionRequestEntity> findByTimetableEntryId(String entryId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from SubstitutionRequestEntity r where r.id = :id")
    java.util.Optional<SubstitutionRequestEntity> findByIdForUpdate(@Param("id") String id);
}

