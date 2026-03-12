package com.gridinsight.backend.FGPM_5.repository;

import com.gridinsight.backend.FGPM_5.entity.ForecastJob;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ForecastJobRepository extends JpaRepository<ForecastJob, Long> {
    // Spring Data JPA handles standard CRUD operations automatically
}