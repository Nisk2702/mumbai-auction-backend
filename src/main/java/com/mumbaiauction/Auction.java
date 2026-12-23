package com.mumbaiauction;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Canonical auction listing.
 * One row per real-world property regardless of how many portals list it.
 */
@Entity
@Table(
    name = "auctions",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_auctions_source_id",
        columnNames = {"source", "source_property_id"}
    )
)
public class Auction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String source;              // IBAPI | BAANKNET

    @Column(name = "source_property_id", nullable = false)
    private String sourcePropertyId;

    private String title;

    @Column(name = "property_type", nullable = false)
    private String propertyType;        // RESIDENTIAL / COMMERCIAL / AGRICULTURAL / INDUSTRIAL / OTHERS

    @Column(name = "property_sub_type")
    private String propertySubType;

    @Column(nullable = false)
    private String state = "Maharashtra";

    private String district;
    private String submarket;           // SOUTH_MUMBAI / WESTERN_SUBURBS / CENTRAL_MUMBAI
    private String locality;

    @Column(name = "full_address", columnDefinition = "TEXT")
    private String fullAddress;

    private String pincode;

    @Column(name = "reserve_price", nullable = false)
    private Long reservePrice;

    @Column(name = "emd_amount")
    private Long emdAmount;

    @Column(name = "area_sqft", precision = 12, scale = 2)
    private BigDecimal areaSqft;

    @Column(name = "built_up_area_sqft", precision = 12, scale = 2)
    private BigDecimal builtUpAreaSqft;

    @Column(name = "auction_date")
    private OffsetDateTime auctionDate;

    @Column(name = "auction_end_date")
    private OffsetDateTime auctionEndDate;

    @Column(name = "emd_deadline")
    private OffsetDateTime emdDeadline;

    @Column(name = "inspection_start")
    private OffsetDateTime inspectionStart;

    @Column(name = "inspection_end")
    private OffsetDateTime inspectionEnd;

    @Column(name = "bank_name")
    private String bankName;

    @Column(name = "possession_type")
    private String possessionType;

    @Column(name = "type_of_action")
    private String typeOfAction;

    @Column(name = "rera_registered", nullable = false)
    private Boolean reraRegistered = false;

    @Column(name = "rera_number")
    private String reraNumber;

    @Column(name = "borrower_name")
    private String borrowerName;

    @Column(name = "legal_encumbrances", columnDefinition = "TEXT")
    private String legalEncumbrances;

    @Column(name = "source_url")
    private String sourceUrl;

    @Column(name = "image_urls", columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private java.util.List<String> imageUrls;

    @Column(name = "ai_summary", columnDefinition = "TEXT")
    private String aiSummary;

    @Column(name = "risk_score", precision = 5, scale = 2)
    private BigDecimal riskScore;

    @Column(name = "risk_level")
    private String riskLevel;          // LOW / MEDIUM / HIGH

    @Column(name = "ai_insights", columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> aiInsights;

    @Column(name = "listing_status", nullable = false)
    private String listingStatus = "UNKNOWN";   // UPCOMING/LIVE/CLOSED/WITHDRAWN/NOT_SEEN/UNKNOWN

    @Column(name = "consecutive_misses", nullable = false)
    private Short consecutiveMisses = 0;

    @Column(name = "first_seen_at", nullable = false)
    private OffsetDateTime firstSeenAt;

    @Column(name = "last_seen_at", nullable = false)
    private OffsetDateTime lastSeenAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    void prePersist() {
        OffsetDateTime now = OffsetDateTime.now();
        if (createdAt == null)   createdAt = now;
        if (firstSeenAt == null) firstSeenAt = now;
        if (lastSeenAt == null)  lastSeenAt = now;
        if (updatedAt == null)   updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = OffsetDateTime.now();
    }

    // ---- Getters & Setters ------------------------------------------------

    public UUID getId() { return id; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getSourcePropertyId() { return sourcePropertyId; }
    public void setSourcePropertyId(String sourcePropertyId) { this.sourcePropertyId = sourcePropertyId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getPropertyType() { return propertyType; }
    public void setPropertyType(String propertyType) { this.propertyType = propertyType; }

    public String getPropertySubType() { return propertySubType; }
    public void setPropertySubType(String propertySubType) { this.propertySubType = propertySubType; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }

    public String getSubmarket() { return submarket; }
    public void setSubmarket(String submarket) { this.submarket = submarket; }

    public String getLocality() { return locality; }
    public void setLocality(String locality) { this.locality = locality; }

    public String getFullAddress() { return fullAddress; }
    public void setFullAddress(String fullAddress) { this.fullAddress = fullAddress; }

    public String getPincode() { return pincode; }
    public void setPincode(String pincode) { this.pincode = pincode; }

    public Long getReservePrice() { return reservePrice; }
    public void setReservePrice(Long reservePrice) { this.reservePrice = reservePrice; }

    public Long getEmdAmount() { return emdAmount; }
    public void setEmdAmount(Long emdAmount) { this.emdAmount = emdAmount; }

    public BigDecimal getAreaSqft() { return areaSqft; }
    public void setAreaSqft(BigDecimal areaSqft) { this.areaSqft = areaSqft; }

    public BigDecimal getBuiltUpAreaSqft() { return builtUpAreaSqft; }
    public void setBuiltUpAreaSqft(BigDecimal builtUpAreaSqft) { this.builtUpAreaSqft = builtUpAreaSqft; }

    public OffsetDateTime getAuctionDate() { return auctionDate; }
    public void setAuctionDate(OffsetDateTime auctionDate) { this.auctionDate = auctionDate; }

    public OffsetDateTime getAuctionEndDate() { return auctionEndDate; }
    public void setAuctionEndDate(OffsetDateTime auctionEndDate) { this.auctionEndDate = auctionEndDate; }

    public OffsetDateTime getEmdDeadline() { return emdDeadline; }
    public void setEmdDeadline(OffsetDateTime emdDeadline) { this.emdDeadline = emdDeadline; }

    public OffsetDateTime getInspectionStart() { return inspectionStart; }
    public void setInspectionStart(OffsetDateTime inspectionStart) { this.inspectionStart = inspectionStart; }

    public OffsetDateTime getInspectionEnd() { return inspectionEnd; }
    public void setInspectionEnd(OffsetDateTime inspectionEnd) { this.inspectionEnd = inspectionEnd; }

    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }

    public String getPossessionType() { return possessionType; }
    public void setPossessionType(String possessionType) { this.possessionType = possessionType; }

    public String getTypeOfAction() { return typeOfAction; }
    public void setTypeOfAction(String typeOfAction) { this.typeOfAction = typeOfAction; }

    public Boolean getReraRegistered() { return reraRegistered; }
    public void setReraRegistered(Boolean reraRegistered) { this.reraRegistered = reraRegistered; }

    public String getReraNumber() { return reraNumber; }
    public void setReraNumber(String reraNumber) { this.reraNumber = reraNumber; }

    public String getBorrowerName() { return borrowerName; }
    public void setBorrowerName(String borrowerName) { this.borrowerName = borrowerName; }

    public String getLegalEncumbrances() { return legalEncumbrances; }
    public void setLegalEncumbrances(String legalEncumbrances) { this.legalEncumbrances = legalEncumbrances; }

    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }

    public java.util.List<String> getImageUrls() { return imageUrls; }
    public void setImageUrls(java.util.List<String> imageUrls) { this.imageUrls = imageUrls; }

    public String getAiSummary() { return aiSummary; }
    public void setAiSummary(String aiSummary) { this.aiSummary = aiSummary; }

    public BigDecimal getRiskScore() { return riskScore; }
    public void setRiskScore(BigDecimal riskScore) { this.riskScore = riskScore; }

    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }

    public Map<String, Object> getAiInsights() { return aiInsights; }
    public void setAiInsights(Map<String, Object> aiInsights) { this.aiInsights = aiInsights; }

    public String getListingStatus() { return listingStatus; }
    public void setListingStatus(String listingStatus) { this.listingStatus = listingStatus; }

    public Short getConsecutiveMisses() { return consecutiveMisses; }
    public void setConsecutiveMisses(Short consecutiveMisses) { this.consecutiveMisses = consecutiveMisses; }

    public OffsetDateTime getFirstSeenAt() { return firstSeenAt; }
    public void setFirstSeenAt(OffsetDateTime firstSeenAt) { this.firstSeenAt = firstSeenAt; }

    public OffsetDateTime getLastSeenAt() { return lastSeenAt; }
    public void setLastSeenAt(OffsetDateTime lastSeenAt) { this.lastSeenAt = lastSeenAt; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
