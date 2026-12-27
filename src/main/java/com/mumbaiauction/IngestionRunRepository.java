package com.mumbaiauction;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface IngestionRunRepository extends JpaRepository<IngestionRun, UUID> {

    /**
     * Returns the most recent run for a source whose status was SUCCESS.
     * Used by the circuit breaker to establish the healthy baseline count.
     */
    @Query(value = """
            SELECT * FROM ingestion_runs
            WHERE source = :source AND status = 'SUCCESS'
            ORDER BY completed_at DESC
            LIMIT 1
            """, nativeQuery = true)
    Optional<IngestionRun> findLastSuccessfulRun(@Param("source") String source);
}
