package com.tssc.backend.repository;

import com.tssc.backend.entity.FacultyEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface FacultyRepository extends JpaRepository<FacultyEntity, String> {
    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from FacultyEntity f where f.id = :id")
    java.util.Optional<FacultyEntity> findByIdForUpdate(@Param("id") String id);
}
