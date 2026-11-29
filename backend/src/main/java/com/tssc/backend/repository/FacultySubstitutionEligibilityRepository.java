package com.tssc.backend.repository;

import com.tssc.backend.entity.FacultySubstitutionEligibilityEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FacultySubstitutionEligibilityRepository
        extends JpaRepository<FacultySubstitutionEligibilityEntity, String> {
    List<FacultySubstitutionEligibilityEntity> findByCourseId(String courseId);
}
