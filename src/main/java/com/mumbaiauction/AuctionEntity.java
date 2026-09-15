package com.mumbaiauction;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * JPA Entity mapped 1:1 to the `mumbai_auctions` table defined in
 * supabase/schema.sql.
 *
 * The `ai_insights` column uses Hibernate 6's built-in JSON mapping
 * (@JdbcTypeCode(SqlTypes.JSON)) which serializes/deserializes the
 * AiInsights POJO to/from the Postgres `jsonb` column type via Jackson
 * (already on the classpath in any Spring Boot Web starter). No extra
 * dependency required.
 */
@Entity
@Table(name = "mumbai_auctions")
public class AuctionEntity {

    @Id
    @GeneratedValue
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "locality", nullable = false)
    private String locality;

    @Enumerated(EnumType.STRING)
    @Column(name = "submarket", nullable = false)
    private Submarket submarket;

    @Column(name = "bank_name", nullable = false)
    private String bankName;

    @Column(name = "reserve_price", nullable = false)
    private Long reservePrice;

    @Column(name = "carpet_area", nullable = false, precision = 10, scale = 2)
    private BigDecimal carpetArea;

    @Column(name = "auction_date", nullable = false)
    private OffsetDateTime auctionDate;

    @Column(name = "raw_notice_url")
    private String rawNoticeUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "property_type", nullable = false)
    private PropertyType propertyType;

    @Column(name = "rera_registered", nullable = false)
    private boolean reraRegistered;

    @Column(name = "rera_number")
    private String reraNumber;

    @Column(name = "legal_encumbrances", columnDefinition = "TEXT")
    private String legalEncumbrances;

    @Enumerated(EnumType.STRING)
    @Column(name = "auction_status", nullable = false)
    private AuctionStatus auctionStatus = AuctionStatus.UPCOMING;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "ai_insights", columnDefinition = "jsonb", nullable = false)
    private AiInsights aiInsights = new AiInsights();

    @Column(name = "account_id")
    private UUID accountId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    // ----- Enums -----
    public enum Submarket { SOUTH_MUMBAI, WESTERN_SUBURBS, CENTRAL_MUMBAI }

    public enum AuctionStatus { UPCOMING, LIVE, SOLD, POSTPONED, CANCELLED }

    public enum PropertyType {
        RESIDENTIAL_APARTMENT, COMMERCIAL_OFFICE, RETAIL_SHOP, INDUSTRIAL_UNIT, PLOT_LAND, WAREHOUSE
    }

    // ----- Getters & Setters -----
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getLocality() { return locality; }
    public void setLocality(String locality) { this.locality = locality; }

    public Submarket getSubmarket() { return submarket; }
    public void setSubmarket(Submarket submarket) { this.submarket = submarket; }

    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }

    public Long getReservePrice() { return reservePrice; }
    public void setReservePrice(Long reservePrice) { this.reservePrice = reservePrice; }

    public BigDecimal getCarpetArea() { return carpetArea; }
    public void setCarpetArea(BigDecimal carpetArea) { this.carpetArea = carpetArea; }

    public OffsetDateTime getAuctionDate() { return auctionDate; }
    public void setAuctionDate(OffsetDateTime auctionDate) { this.auctionDate = auctionDate; }

    public String getRawNoticeUrl() { return rawNoticeUrl; }
    public void setRawNoticeUrl(String rawNoticeUrl) { this.rawNoticeUrl = rawNoticeUrl; }

    public PropertyType getPropertyType() { return propertyType; }
    public void setPropertyType(PropertyType propertyType) { this.propertyType = propertyType; }

    public boolean isReraRegistered() { return reraRegistered; }
    public void setReraRegistered(boolean reraRegistered) { this.reraRegistered = reraRegistered; }

    public String getReraNumber() { return reraNumber; }
    public void setReraNumber(String reraNumber) { this.reraNumber = reraNumber; }

    public String getLegalEncumbrances() { return legalEncumbrances; }
    public void setLegalEncumbrances(String legalEncumbrances) { this.legalEncumbrances = legalEncumbrances; }

    public AuctionStatus getAuctionStatus() { return auctionStatus; }
    public void setAuctionStatus(AuctionStatus auctionStatus) { this.auctionStatus = auctionStatus; }

    public AiInsights getAiInsights() { return aiInsights; }
    public void setAiInsights(AiInsights aiInsights) { this.aiInsights = aiInsights; }

    public UUID getAccountId() { return accountId; }
    public void setAccountId(UUID accountId) { this.accountId = accountId; }

    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
