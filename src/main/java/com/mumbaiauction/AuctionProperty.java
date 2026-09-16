package com.mumbaiauction;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Map;

@Entity
@Table(name = "auction_properties")
public class AuctionProperty {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String propertyId;
    private String locality;
    private String submarket;
    private String bankName;
    private Long reservePrice;
    private Long emdAmount;
    private OffsetDateTime emdLastDate;
    private OffsetDateTime auctionStartDate;
    private OffsetDateTime auctionEndDate;
    private String propertyType;
    private Boolean reraRegistered;
    private String reraNumber;
    private String legalEncumbrances;
    private String rawNoticeUrl;

    @Column(columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> aiInsights;

    private OffsetDateTime createdAt;

    // Getters & Setters
    public Long getId() { return id; }

    public String getPropertyId() { return propertyId; }
    public void setPropertyId(String propertyId) { this.propertyId = propertyId; }

    public String getLocality() { return locality; }
    public void setLocality(String locality) { this.locality = locality; }

    public String getSubmarket() { return submarket; }
    public void setSubmarket(String submarket) { this.submarket = submarket; }

    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }

    public Long getReservePrice() { return reservePrice; }
    public void setReservePrice(Long reservePrice) { this.reservePrice = reservePrice; }

    public Long getEmdAmount() { return emdAmount; }
    public void setEmdAmount(Long emdAmount) { this.emdAmount = emdAmount; }

    public OffsetDateTime getEmdLastDate() { return emdLastDate; }
    public void setEmdLastDate(OffsetDateTime emdLastDate) { this.emdLastDate = emdLastDate; }

    public OffsetDateTime getAuctionStartDate() { return auctionStartDate; }
    public void setAuctionStartDate(OffsetDateTime auctionStartDate) { this.auctionStartDate = auctionStartDate; }

    public OffsetDateTime getAuctionEndDate() { return auctionEndDate; }
    public void setAuctionEndDate(OffsetDateTime auctionEndDate) { this.auctionEndDate = auctionEndDate; }

    public String getPropertyType() { return propertyType; }
    public void setPropertyType(String propertyType) { this.propertyType = propertyType; }

    public Boolean getReraRegistered() { return reraRegistered; }
    public void setReraRegistered(Boolean reraRegistered) { this.reraRegistered = reraRegistered; }

    public String getReraNumber() { return reraNumber; }
    public void setReraNumber(String reraNumber) { this.reraNumber = reraNumber; }

    public String getLegalEncumbrances() { return legalEncumbrances; }
    public void setLegalEncumbrances(String legalEncumbrances) { this.legalEncumbrances = legalEncumbrances; }

    public String getRawNoticeUrl() { return rawNoticeUrl; }
    public void setRawNoticeUrl(String rawNoticeUrl) { this.rawNoticeUrl = rawNoticeUrl; }

    public Map<String, Object> getAiInsights() { return aiInsights; }
    public void setAiInsights(Map<String, Object> aiInsights) { this.aiInsights = aiInsights; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}
