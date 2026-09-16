package com.mumbaiauction;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AuctionPropertyRepository extends JpaRepository<AuctionProperty, Long> {

    @Query(value = """
            SELECT * FROM auction_properties ap
            WHERE (:submarket IS NULL OR ap.submarket = :submarket)
              AND (:minPrice IS NULL OR ap.reserve_price >= :minPrice)
              AND (:maxPrice IS NULL OR ap.reserve_price <= :maxPrice)
              AND (:locality IS NULL OR LOWER(ap.locality) LIKE LOWER(CONCAT('%', :locality, '%')))
            ORDER BY ap.auction_start_date ASC
            """,
            countQuery = """
            SELECT COUNT(*) FROM auction_properties ap
            WHERE (:submarket IS NULL OR ap.submarket = :submarket)
              AND (:minPrice IS NULL OR ap.reserve_price >= :minPrice)
              AND (:maxPrice IS NULL OR ap.reserve_price <= :maxPrice)
              AND (:locality IS NULL OR LOWER(ap.locality) LIKE LOWER(CONCAT('%', :locality, '%')))
            """,
            nativeQuery = true)
    Page<AuctionProperty> findForDashboard(
            @Param("submarket") String submarket,
            @Param("minPrice") Long minPrice,
            @Param("maxPrice") Long maxPrice,
            @Param("locality") String locality,
            Pageable pageable
    );
}
