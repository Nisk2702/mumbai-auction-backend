package com.mumbaiauction;

import java.util.List;
import java.util.Map;

/**
 * Inbound payload for POST /api/v1/internal/auctions.
 *
 * Both old fields (propertyId, submarket) and new fields (source,
 * sourcePropertyId, district, areaSqft, …) are supported.
 * Legacy workers that only send the old fields still work because
 * the controller falls back to propertyId when sourcePropertyId is absent.
 */
public class AuctionIngestRequest {

    // --- Source identity ---
    private String source;              // "IBAPI" | "BAANKNET" — new
    private String sourcePropertyId;    // portal's own ID       — new
    private String propertyId;          // legacy alias for sourcePropertyId

    // --- Content hash (for skip-unchanged logic) ---
    private String contentHash;         // SHA-256 of mutable fields — new

    // --- Property identity ---
    private String title;
    private String propertyType;
    private String propertySubType;     // new

    // --- Geography ---
    private String state;
    private String district;            // new
    private String submarket;
    private String locality;
    private String fullAddress;         // new
    private String pincode;             // new

    // --- Economics ---
    private Long reservePrice;
    private Long emdAmount;
    private Double areaSqft;            // new
    private Double builtUpAreaSqft;     // new

    // --- Dates ---
    private String auctionStartDate;
    private String auctionEndDate;
    private String emdLastDate;
    private String inspectionStart;     // new
    private String inspectionEnd;       // new

    // --- Descriptive ---
    private String bankName;
    private String possessionType;      // new
    private String typeOfAction;        // new
    private Boolean reraRegistered;
    private String reraNumber;
    private String borrowerName;        // new
    private String legalEncumbrances;
    private String rawNoticeUrl;
    private List<String> imageUrls;     // new

    // --- AI enrichment ---
    private Map<String, Object> aiInsights;

    // --- Raw source payload (stored verbatim in auction_source_records) ---
    private Map<String, Object> rawPayload; // new

    // ---- Getters & Setters ------------------------------------------------

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getSourcePropertyId() { return sourcePropertyId; }
    public void setSourcePropertyId(String sourcePropertyId) { this.sourcePropertyId = sourcePropertyId; }

    public String getPropertyId() { return propertyId; }
    public void setPropertyId(String propertyId) { this.propertyId = propertyId; }

    public String getContentHash() { return contentHash; }
    public void setContentHash(String contentHash) { this.contentHash = contentHash; }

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

    public Double getAreaSqft() { return areaSqft; }
    public void setAreaSqft(Double areaSqft) { this.areaSqft = areaSqft; }

    public Double getBuiltUpAreaSqft() { return builtUpAreaSqft; }
    public void setBuiltUpAreaSqft(Double builtUpAreaSqft) { this.builtUpAreaSqft = builtUpAreaSqft; }

    public String getAuctionStartDate() { return auctionStartDate; }
    public void setAuctionStartDate(String auctionStartDate) { this.auctionStartDate = auctionStartDate; }

    public String getAuctionEndDate() { return auctionEndDate; }
    public void setAuctionEndDate(String auctionEndDate) { this.auctionEndDate = auctionEndDate; }

    public String getEmdLastDate() { return emdLastDate; }
    public void setEmdLastDate(String emdLastDate) { this.emdLastDate = emdLastDate; }

    public String getInspectionStart() { return inspectionStart; }
    public void setInspectionStart(String inspectionStart) { this.inspectionStart = inspectionStart; }

    public String getInspectionEnd() { return inspectionEnd; }
    public void setInspectionEnd(String inspectionEnd) { this.inspectionEnd = inspectionEnd; }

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

    public String getRawNoticeUrl() { return rawNoticeUrl; }
    public void setRawNoticeUrl(String rawNoticeUrl) { this.rawNoticeUrl = rawNoticeUrl; }

    public List<String> getImageUrls() { return imageUrls; }
    public void setImageUrls(List<String> imageUrls) { this.imageUrls = imageUrls; }

    public Map<String, Object> getAiInsights() { return aiInsights; }
    public void setAiInsights(Map<String, Object> aiInsights) { this.aiInsights = aiInsights; }

    public Map<String, Object> getRawPayload() { return rawPayload; }
    public void setRawPayload(Map<String, Object> rawPayload) { this.rawPayload = rawPayload; }
}
