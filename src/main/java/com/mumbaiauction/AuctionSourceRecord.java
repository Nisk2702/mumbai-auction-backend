package com.mumbaiauction;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Preserves the original raw payload from every portal.
 * When the same property appears on both IBAPI and BAANKNET,
 * you get two rows here pointing at one row in auctions.
 */
@Entity
@Table(
    name = "auction_source_records",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_source_records_source_id",
        columnNames = {"source", "source_property_id"}
    )
)
public class AuctionSourceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "auction_id")
    private Auction auction;

    @Column(nullable = false)
    private String source;

    @Column(name = "source_property_id", nullable = false)
    private String sourcePropertyId;

    @Column(name = "source_url")
    private String sourceUrl;

    @Column(name = "raw_payload", columnDefinition = "jsonb", nullable = false)
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> rawPayload;

    @Column(name = "content_hash")
    private String contentHash;

    @Column(name = "first_seen_at", nullable = false)
    private OffsetDateTime firstSeenAt = OffsetDateTime.now();

    @Column(name = "last_seen_at", nullable = false)
    private OffsetDateTime lastSeenAt = OffsetDateTime.now();

    // ---- Getters & Setters ------------------------------------------------

    public UUID getId() { return id; }

    public Auction getAuction() { return auction; }
    public void setAuction(Auction auction) { this.auction = auction; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getSourcePropertyId() { return sourcePropertyId; }
    public void setSourcePropertyId(String sourcePropertyId) { this.sourcePropertyId = sourcePropertyId; }

    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }

    public Map<String, Object> getRawPayload() { return rawPayload; }
    public void setRawPayload(Map<String, Object> rawPayload) { this.rawPayload = rawPayload; }

    public String getContentHash() { return contentHash; }
    public void setContentHash(String contentHash) { this.contentHash = contentHash; }

    public OffsetDateTime getFirstSeenAt() { return firstSeenAt; }
    public void setFirstSeenAt(OffsetDateTime firstSeenAt) { this.firstSeenAt = firstSeenAt; }

    public OffsetDateTime getLastSeenAt() { return lastSeenAt; }
    public void setLastSeenAt(OffsetDateTime lastSeenAt) { this.lastSeenAt = lastSeenAt; }
}
