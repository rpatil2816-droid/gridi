package com.gridinsight.backend.LMDAM_4.repository;

import com.gridinsight.backend.LMDAM_4.entity.LoadData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface LoadDataRepository extends JpaRepository<LoadData, Long> {

    /**
     * Returns all hourly load readings for a zone between two timestamps,
     * ordered chronologically.  Used by the Forecast module to fetch the
     * "last 14 days of historical load data".
     */
    List<LoadData> findByZoneIdAndTimestampBetweenOrderByTimestampAsc(
            String zoneId, LocalDateTime from, LocalDateTime to);
}

