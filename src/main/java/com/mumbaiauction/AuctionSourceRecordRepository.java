package com.mumbaiauction;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AuctionSourceRecordRepository extends JpaRepository<AuctionSourceRecord, UUID> {

    Optional<AuctionSourceRecord> findBySourceAndSourcePropertyId(String source, String sourcePropertyId);

    /** Stored content hashes for a source. NULL hashes (not yet enriched) are excluded. */
    @Query("SELECT r.contentHash FROM AuctionSourceRecord r " +
           "WHERE r.source = :source AND r.contentHash IS NOT NULL")
    List<String> findContentHashesBySource(@Param("source") String source);
}
