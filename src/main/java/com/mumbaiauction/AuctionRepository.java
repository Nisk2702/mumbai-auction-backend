package com.mumbaiauction;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface AuctionRepository extends JpaRepository<AuctionEntity, UUID> {

    /**
     * Server-side paginated dashboard query used by GET /api/v1/auctions.
     * Returns auctions visible to a given account (account-scoped records
     * OR globally-visible records where account_id IS NULL), optionally
     * filtered by Mumbai submarket, price range, locality substring, and
     * lifecycle status. All filter params are nullable — pass null to skip.
     */
    @Query("""
            SELECT a FROM AuctionEntity a
            WHERE (a.accountId = :accountId OR a.accountId IS NULL)
              AND (:submarket IS NULL OR a.submarket = :submarket)
              AND (:minPrice IS NULL OR a.reservePrice >= :minPrice)
              AND (:maxPrice IS NULL OR a.reservePrice <= :maxPrice)
              AND (:locality IS NULL OR LOWER(a.locality) LIKE LOWER(CONCAT('%', :locality, '%')))
              AND (:status IS NULL OR a.auctionStatus = :status)
            ORDER BY a.auctionDate ASC
            """)
    Page<AuctionEntity> findForDashboard(
            @Param("accountId") UUID accountId,
            @Param("submarket") AuctionEntity.Submarket submarket,
            @Param("minPrice") Long minPrice,
            @Param("maxPrice") Long maxPrice,
            @Param("locality") String locality,
            @Param("status") AuctionEntity.AuctionStatus status,
            Pageable pageable
    );

    /**
     * Count of auctions currently upcoming or live, for the header metrics grid.
     */
    @Query("""
            SELECT COUNT(a) FROM AuctionEntity a
            WHERE (a.accountId = :accountId OR a.accountId IS NULL)
              AND a.auctionStatus IN (com.mumbaiauction.saas.auction.AuctionEntity.AuctionStatus.UPCOMING,
                                       com.mumbaiauction.saas.auction.AuctionEntity.AuctionStatus.LIVE)
            """)
    long countActiveAuctions(@Param("accountId") UUID accountId);

    /**
     * Average discount vs. market, read directly out of the ai_insights JSONB
     * column using Postgres' `->>` text-extraction operator, demonstrating
     * native JSONB querying without needing extra columns.
     */
    @Query(value = """
            SELECT AVG(CAST(ai_insights ->> 'valuationGapPct' AS numeric))
            FROM mumbai_auctions
            WHERE (account_id = :accountId OR account_id IS NULL)
              AND ai_insights ? 'valuationGapPct'
            """, nativeQuery = true)
    Double averageValuationGapPct(@Param("accountId") UUID accountId);

    @Query(value = """
            SELECT AVG(CAST(ai_insights ->> 'riskIndex' AS numeric))
            FROM mumbai_auctions
            WHERE (account_id = :accountId OR account_id IS NULL)
              AND ai_insights ? 'riskIndex'
            """, nativeQuery = true)
    Double averageRiskIndex(@Param("accountId") UUID accountId);

    long countByBankNameIgnoreCase(String bankName);
}
