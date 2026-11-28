package com.tssc.backend.repository;

import com.tssc.backend.entity.ProgramEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProgramRepository extends JpaRepository<ProgramEntity, String> {
}


