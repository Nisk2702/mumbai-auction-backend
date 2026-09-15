package com.mumbaiauction;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.io.Serializable;

/**
 * Maps directly to the `ai_insights` JSONB column on `mumbai_auctions`.
 * Populated by the Python worker (main.py) and persisted as-is via
 * Hibernate 6's native JSON type support (see AuctionEntity#aiInsights).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AiInsights implements Serializable {

    private Double riskIndex;              // 0 (low risk) - 100 (high risk)
    private Double valuationGapPct;         // (marketEstimate - reservePrice) / marketEstimate * 100
    private Long marketPriceEstimateInr;    // modeled comparable market price, INR
    private String rationale;               // human-readable risk rationale
    private String summary;                 // plain-English AI summary of the listing
    private String generatedAt;             // ISO-8601 timestamp of when this was computed

    public AiInsights() {}

    public Double getRiskIndex() { return riskIndex; }
    public void setRiskIndex(Double riskIndex) { this.riskIndex = riskIndex; }

    public Double getValuationGapPct() { return valuationGapPct; }
    public void setValuationGapPct(Double valuationGapPct) { this.valuationGapPct = valuationGapPct; }

    public Long getMarketPriceEstimateInr() { return marketPriceEstimateInr; }
    public void setMarketPriceEstimateInr(Long marketPriceEstimateInr) { this.marketPriceEstimateInr = marketPriceEstimateInr; }

    public String getRationale() { return rationale; }
    public void setRationale(String rationale) { this.rationale = rationale; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public String getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(String generatedAt) { this.generatedAt = generatedAt; }
}
