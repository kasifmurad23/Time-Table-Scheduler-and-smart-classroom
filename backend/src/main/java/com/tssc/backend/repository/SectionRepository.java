package com.tssc.backend.repository;

import com.tssc.backend.entity.SectionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SectionRepository extends JpaRepository<SectionEntity, String> {
    java.util.Optional<SectionEntity> findByCodeIgnoreCase(String code);
}


