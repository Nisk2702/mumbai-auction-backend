package com.mumbaiauction;

import java.util.Map;

public class AuctionIngestRequest {
    private String propertyId;
    private String locality;
    private String submarket;
    private String bankName;
    private Long reservePrice;
    private Long emdAmount;
    private String emdLastDate;
    private String auctionStartDate;
    private String auctionEndDate;
    private String propertyType;
    private Boolean reraRegistered;
    private String reraNumber;
    private String legalEncumbrances;
    private String rawNoticeUrl;
    private Map<String, Object> aiInsights;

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

    public String getEmdLastDate() { return emdLastDate; }
    public void setEmdLastDate(String emdLastDate) { this.emdLastDate = emdLastDate; }

    public String getAuctionStartDate() { return auctionStartDate; }
    public void setAuctionStartDate(String auctionStartDate) { this.auctionStartDate = auctionStartDate; }

    public String getAuctionEndDate() { return auctionEndDate; }
    public void setAuctionEndDate(String auctionEndDate) { this.auctionEndDate = auctionEndDate; }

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
}
