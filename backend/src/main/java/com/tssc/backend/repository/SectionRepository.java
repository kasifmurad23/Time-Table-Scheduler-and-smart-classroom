package com.tssc.backend.repository;

import com.tssc.backend.entity.SectionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface SectionRepository extends JpaRepository<SectionEntity, String> {
    java.util.Optional<SectionEntity> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SectionEntity s where s.id = :id")
    java.util.Optional<SectionEntity> findByIdForUpdate(@Param("id") String id);
}

