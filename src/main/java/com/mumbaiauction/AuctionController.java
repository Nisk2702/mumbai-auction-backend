package com.mumbaiauction;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * REST layer for the mumbai_auctions domain.
 *
 * - CORS is restricted to the deployed Vercel frontend origin via the
 *   ${allowed.cors.origin} property (bound from the ALLOWED_CORS_ORIGIN
 *   env var on Render), resolved into the @CrossOrigin annotation by
 *   Spring's embedded value resolver.
 * - POST /api/v1/internal/auctions is machine-to-machine only, called by
 *   the Render Cron Job (pipeline/main.py), authenticated via a shared
 *   secret compared against ${internal.auth.secret}.
 * - GET /api/v1/auctions is the public dashboard read endpoint, with
 *   server-side pagination and Mumbai micro-market filtering.
 */
@CrossOrigin(origins = "${allowed.cors.origin}")
@RestController
@RequestMapping("/api/v1")
public class AuctionController {

    private final AuctionRepository auctionRepository;

    @Value("${internal.auth.secret}")
    private String internalAuthSecret;

    public AuctionController(AuctionRepository auctionRepository) {
        this.auctionRepository = auctionRepository;
    }

    // =================================================================
    // 1. INTERNAL INGESTION ENDPOINT — called by pipeline/main.py
    // =================================================================
    @PostMapping("/internal/auctions")
    public ResponseEntity<?> ingestAuction(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secretHeader,
            @Valid @RequestBody AuctionIngestRequest request
    ) {
        if (secretHeader == null || !secretHeader.equals(internalAuthSecret)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ErrorResponse("Invalid or missing X-Internal-Secret header"));
        }

        AuctionEntity entity = new AuctionEntity();
        entity.setLocality(request.locality());
        entity.setSubmarket(request.submarket() != null ? AuctionEntity.Submarket.valueOf(request.submarket()) : null);
        entity.setBankName(request.bankName());
        entity.setReservePrice(request.reservePrice());
        entity.setCarpetArea(request.carpetArea() != null ? java.math.BigDecimal.valueOf(request.carpetArea()) : null);
        entity.setAuctionDate(request.auctionDate() != null ? OffsetDateTime.parse(request.auctionDate()) : null);
        entity.setRawNoticeUrl(request.rawNoticeUrl());
        entity.setPropertyType(request.propertyType() != null ? AuctionEntity.PropertyType.valueOf(request.propertyType()) : null);
        entity.setReraRegistered(Boolean.TRUE.equals(request.reraRegistered()));
        entity.setReraNumber(request.reraNumber());
        entity.setLegalEncumbrances(request.legalEncumbrances());
        entity.setAuctionStatus(AuctionEntity.AuctionStatus.UPCOMING);

        if (request.aiInsights() != null) {
            AiInsights insights = new AiInsights();
            insights.setRiskIndex(request.aiInsights().riskIndex());
            insights.setValuationGapPct(request.aiInsights().valuationGapPct());
            insights.setMarketPriceEstimateInr(request.aiInsights().marketPriceEstimateInr());
            insights.setRationale(request.aiInsights().rationale());
            insights.setSummary(request.aiInsights().summary());
            insights.setGeneratedAt(request.aiInsights().generatedAt());
            entity.setAiInsights(insights);
        }

        AuctionEntity saved = auctionRepository.save(entity);
        return ResponseEntity.status(HttpStatus.CREATED).body(new IngestResponse(saved.getId(), "INGESTED"));
    }

    // =================================================================
    // 2. MULTI-TENANT DASHBOARD ENDPOINT — called by the Next.js frontend
    // =================================================================
    @GetMapping("/auctions")
    public ResponseEntity<AuctionListResponse> listAuctions(
            // TODO: replace with real Supabase-JWT-derived account resolution
            @RequestHeader(value = "X-Account-Id", required = false) UUID accountIdHeader,
            @RequestParam(required = false) String submarket,   // SOUTH_MUMBAI | WESTERN_SUBURBS | CENTRAL_MUMBAI
            @RequestParam(required = false) Long minPrice,
            @RequestParam(required = false) Long maxPrice,
            @RequestParam(required = false) String locality,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        // Fallback to the seeded demo account if no auth context is wired up yet.
        UUID accountId = Objects.requireNonNullElse(
                accountIdHeader, UUID.fromString("00000000-0000-0000-0000-000000000001"));

        AuctionEntity.Submarket submarketEnum =
                submarket != null ? AuctionEntity.Submarket.valueOf(submarket) : null;
        AuctionEntity.AuctionStatus statusEnum =
                status != null ? AuctionEntity.AuctionStatus.valueOf(status) : null;

        Pageable pageable = PageRequest.of(page, size);
        Page<AuctionEntity> result = auctionRepository.findForDashboard(
                accountId, submarketEnum, minPrice, maxPrice, locality, statusEnum, pageable
        );

        List<AuctionSummaryDTO> items = result.getContent().stream()
                .map(AuctionSummaryDTO::fromEntity)
                .toList();

        long activeCount = auctionRepository.countActiveAuctions(accountId);
        Double avgGap = auctionRepository.averageValuationGapPct(accountId);
        Double avgRisk = auctionRepository.averageRiskIndex(accountId);

        DashboardMetrics metrics = new DashboardMetrics(
                activeCount,
                avgGap != null ? avgGap : 0.0,
                avgRisk != null ? avgRisk : 0.0,
                result.getTotalElements()
        );

        AuctionListResponse response = new AuctionListResponse(
                items, metrics, page, size, result.getTotalPages(), result.getTotalElements()
        );
        return ResponseEntity.ok(response);
    }

    // =================================================================
    // DTOs
    // =================================================================

    /** Nested AI insights payload, matching the ai_insights JSONB shape. */
    public record AiInsightsPayload(
            Double riskIndex,
            Double valuationGapPct,
            Long marketPriceEstimateInr,
            String rationale,
            String summary,
            String generatedAt
    ) {}

    /** Payload accepted from pipeline/main.py */
    public record AuctionIngestRequest(
            String locality,
            String submarket,
            String bankName,
            Long reservePrice,
            Double carpetArea,
            String auctionDate,
            String rawNoticeUrl,
            String propertyType,
            Boolean reraRegistered,
            String reraNumber,
            String legalEncumbrances,
            AiInsightsPayload aiInsights
    ) {}

    public record IngestResponse(UUID id, String status) {}

    public record ErrorResponse(String message) {}

    /** Lightweight projection returned to the dashboard table. */
    public record AuctionSummaryDTO(
            UUID id,
            String locality,
            String submarket,
            String bankName,
            Long reservePrice,
            java.math.BigDecimal carpetArea,
            OffsetDateTime auctionDate,
            String rawNoticeUrl,
            String propertyType,
            boolean reraRegistered,
            String reraNumber,
            String auctionStatus,
            Double riskIndex,
            Double valuationGapPct,
            Long marketPriceEstimateInr,
            String aiSummary
    ) {
        static AuctionSummaryDTO fromEntity(AuctionEntity e) {
            AiInsights ai = e.getAiInsights();
            return new AuctionSummaryDTO(
                    e.getId(),
                    e.getLocality(),
                    e.getSubmarket().name(),
                    e.getBankName(),
                    e.getReservePrice(),
                    e.getCarpetArea(),
                    e.getAuctionDate(),
                    e.getRawNoticeUrl(),
                    e.getPropertyType().name(),
                    e.isReraRegistered(),
                    e.getReraNumber(),
                    e.getAuctionStatus().name(),
                    ai != null ? ai.getRiskIndex() : null,
                    ai != null ? ai.getValuationGapPct() : null,
                    ai != null ? ai.getMarketPriceEstimateInr() : null,
                    ai != null ? ai.getSummary() : null
            );
        }
    }

    public record DashboardMetrics(
            long totalActiveAuctions,
            double avgValuationGapPct,
            double avgRiskIndex,
            long totalMatchingRecords
    ) {}

    public record AuctionListResponse(
            List<AuctionSummaryDTO> auctions,
            DashboardMetrics metrics,
            int page,
            int size,
            int totalPages,
            long totalElements
    ) {}
}
