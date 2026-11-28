package com.tssc.backend.repository;

import com.tssc.backend.entity.SubstitutionCandidateEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubstitutionCandidateRepository extends JpaRepository<SubstitutionCandidateEntity, String> {
    java.util.List<SubstitutionCandidateEntity> findByRequestId(String requestId);

    java.util.List<SubstitutionCandidateEntity> findByFacultyIdAndResponse(String facultyId, String response);

    java.util.Optional<SubstitutionCandidateEntity> findByRequestIdAndFacultyId(String requestId, String facultyId);
}


