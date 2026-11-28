package com.tssc.backend.repository;

import com.tssc.backend.entity.FacultyQualificationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FacultyQualificationRepository extends JpaRepository<FacultyQualificationEntity, String> {
    List<FacultyQualificationEntity> findByFacultyId(String facultyId);

    void deleteByFacultyId(String facultyId);
}
