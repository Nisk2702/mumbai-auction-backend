package com.mumbaiauction;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AuctionSourceRecordRepository extends JpaRepository<AuctionSourceRecord, UUID> {

    Optional<AuctionSourceRecord> findBySourceAndSourcePropertyId(String source, String sourcePropertyId);
}
