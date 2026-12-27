package com.mumbaiauction;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AuctionRepository extends JpaRepository<Auction, UUID> {

    Optional<Auction> findBySourceAndSourcePropertyId(String source, String sourcePropertyId);

    @Query(value = """
            SELECT * FROM auctions a
            WHERE (:submarket IS NULL OR a.submarket = :submarket)
              AND (:district  IS NULL OR a.district  = :district)
              AND (:minPrice  IS NULL OR a.reserve_price >= :minPrice)
              AND (:maxPrice  IS NULL OR a.reserve_price <= :maxPrice)
              AND (:locality  IS NULL OR LOWER(a.locality) LIKE LOWER(CONCAT('%', :locality, '%')))
              AND (:status    IS NULL OR a.listing_status = :status)
            ORDER BY a.auction_date ASC NULLS LAST, a.first_seen_at DESC
            """,
            countQuery = """
            SELECT COUNT(*) FROM auctions a
            WHERE (:submarket IS NULL OR a.submarket = :submarket)
              AND (:district  IS NULL OR a.district  = :district)
              AND (:minPrice  IS NULL OR a.reserve_price >= :minPrice)
              AND (:maxPrice  IS NULL OR a.reserve_price <= :maxPrice)
              AND (:locality  IS NULL OR LOWER(a.locality) LIKE LOWER(CONCAT('%', :locality, '%')))
              AND (:status    IS NULL OR a.listing_status = :status)
            """,
            nativeQuery = true)
    Page<Auction> findForDashboard(
            @Param("submarket") String submarket,
            @Param("district")  String district,
            @Param("minPrice")  Long minPrice,
            @Param("maxPrice")  Long maxPrice,
            @Param("locality")  String locality,
            @Param("status")    String status,
            Pageable pageable
    );

    /**
     * Increments consecutive_misses for all UPCOMING/LIVE/UNKNOWN listings
     * from a given source that were NOT seen in this run (i.e. not in the
     * provided set of source_property_ids). Called at end of each run.
     * Only marks NOT_SEEN after >= 3 misses — never deletes.
     */
    @Modifying
    @Query(value = """
            UPDATE auctions
            SET consecutive_misses = consecutive_misses + 1,
                listing_status = CASE
                    WHEN consecutive_misses + 1 >= 3 AND listing_status NOT IN ('CLOSED','WITHDRAWN')
                    THEN 'NOT_SEEN'
                    ELSE listing_status
                END,
                updated_at = NOW()
            WHERE source = :source
              AND listing_status IN ('UPCOMING','LIVE','UNKNOWN')
              AND source_property_id NOT IN (:seenIds)
            """,
            nativeQuery = true)
    int markConsecutiveMisses(
            @Param("source")   String source,
            @Param("seenIds")  java.util.Collection<String> seenIds
    );

    /**
     * Marks listings as seen in this run: resets the miss counter and revives
     * NOT_SEEN rows. Needed because unchanged listings are no longer POSTed,
     * so the per-row 204 path that used to reset the counter never runs.
     */
    @Modifying
    @Query(value = """
            UPDATE auctions
            SET consecutive_misses = 0,
                last_seen_at = NOW(),
                listing_status = CASE WHEN listing_status = 'NOT_SEEN'
                                      THEN 'UNKNOWN' ELSE listing_status END
            WHERE source = :source
              AND source_property_id IN (:seenIds)
            """,
            nativeQuery = true)
    int markSeen(
            @Param("source")   String source,
            @Param("seenIds")  java.util.Collection<String> seenIds
    );

    /**
     * Semantic search through the match_auctions() SQL function (pgvector).
     * Returns auction ids, nearest first. The explicit casts stop Postgres
     * failing to resolve the function when a filter is NULL.
     */
    @Query(value = """
            SELECT CAST(m.id AS text)
            FROM match_auctions(CAST(:vec AS vector),
                                CAST(:maxPrice AS bigint),
                                CAST(:area AS text),
                                CAST(:k AS integer)) m
            """,
            nativeQuery = true)
    List<String> semanticSearchIds(
            @Param("vec")      String vectorLiteral,
            @Param("maxPrice") Long maxPrice,
            @Param("area")     String submarket,
            @Param("k")        int limit
    );

    /** Drops the RAG vector so rag.py re-embeds the row with its new text. */
    @Modifying
    @Query(value = "UPDATE auctions SET embedding = NULL WHERE id = :id", nativeQuery = true)
    int clearEmbedding(@Param("id") UUID id);
}
