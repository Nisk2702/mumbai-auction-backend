package com.mumbaiauction;

import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@CrossOrigin(origins = "${allowed.cors.origin}", allowedHeaders = "*",
        methods = {RequestMethod.GET, RequestMethod.POST, RequestMethod.OPTIONS})
@RestController
@RequestMapping("/api/v1")
public class AuctionIngestController {

    private final AuctionRepository auctionRepo;
    private final AuctionSourceRecordRepository sourceRecordRepo;
    private final IngestionRunRepository runRepo;

    @Value("${internal.auth.secret}")
    private String internalSecret;

    public AuctionIngestController(
            AuctionRepository auctionRepo,
            AuctionSourceRecordRepository sourceRecordRepo,
            IngestionRunRepository runRepo) {
        this.auctionRepo = auctionRepo;
        this.sourceRecordRepo = sourceRecordRepo;
        this.runRepo = runRepo;
    }

    // -------------------------------------------------------------------------
    // POST /api/v1/internal/auctions  — idempotent upsert
    // Returns 201 on insert, 200 on update, 204 when nothing changed (hash match).
    // -------------------------------------------------------------------------
    @PostMapping("/internal/auctions")
    @Transactional
    public ResponseEntity<?> ingest(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret,
            @RequestBody AuctionIngestRequest req) {

        if (secret == null || !secret.equals(internalSecret))
            return ResponseEntity.status(403).build();

        String source         = req.getSource() != null ? req.getSource() : "BAANKNET";
        String sourcePropId   = req.getSourcePropertyId() != null
                                ? req.getSourcePropertyId()
                                : req.getPropertyId();   // backward compat
        String contentHash    = req.getContentHash();

        // --- Check source record first (cheapest lookup) ---
        var existingRecord = sourceRecordRepo.findBySourceAndSourcePropertyId(source, sourcePropId);

        if (existingRecord.isPresent()) {
            var rec = existingRecord.get();
            // If hash matches, nothing changed — skip entirely
            if (contentHash != null && contentHash.equals(rec.getContentHash())) {
                // Still update last_seen_at so consecutive_misses logic works correctly
                rec.setLastSeenAt(OffsetDateTime.now());
                sourceRecordRepo.save(rec);
                // Also reset consecutive_misses on the parent auction
                var auction = rec.getAuction();
                if (auction != null) {
                    auction.setConsecutiveMisses((short) 0);
                    auction.setLastSeenAt(OffsetDateTime.now());
                    auctionRepo.save(auction);
                }
                return ResponseEntity.noContent().build(); // 204 — no change
            }
            // Hash changed → update the canonical auction row
            var auction = rec.getAuction();
            if (auction != null) {
                String embedBefore = embedKey(auction);
                applyFields(auction, req);
                auction.setLastSeenAt(OffsetDateTime.now());
                auction.setConsecutiveMisses((short) 0);
                auctionRepo.save(auction);
                // The RAG vector is built from these fields; a stale vector
                // would match on the old locality/submarket/price.
                if (!embedBefore.equals(embedKey(auction))) {
                    auctionRepo.clearEmbedding(auction.getId());
                }
            }
            rec.setContentHash(contentHash);
            rec.setLastSeenAt(OffsetDateTime.now());
            if (req.getRawPayload() != null) rec.setRawPayload(req.getRawPayload());
            sourceRecordRepo.save(rec);
            return ResponseEntity.ok(Map.of("action", "updated", "id", auction != null ? auction.getId() : ""));
        }

        // --- New listing: create auction + source record ---
        Auction auction = new Auction();
        auction.setSource(source);
        auction.setSourcePropertyId(sourcePropId);
        applyFields(auction, req);
        auction.setListingStatus(deriveListingStatus(auction));
        auction = auctionRepo.save(auction);

        AuctionSourceRecord rec = new AuctionSourceRecord();
        rec.setAuction(auction);
        rec.setSource(source);
        rec.setSourcePropertyId(sourcePropId);
        rec.setSourceUrl(req.getRawNoticeUrl());
        rec.setContentHash(contentHash);
        rec.setRawPayload(req.getRawPayload() != null ? req.getRawPayload() : Map.of());
        sourceRecordRepo.save(rec);

        return ResponseEntity.status(201).body(Map.of("action", "inserted", "id", auction.getId()));
    }

    // -------------------------------------------------------------------------
    // POST /api/v1/internal/ingestion-runs  — open a new run
    // -------------------------------------------------------------------------
    @PostMapping("/internal/ingestion-runs")
    public ResponseEntity<?> openRun(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret,
            @RequestBody Map<String, String> body) {

        if (secret == null || !secret.equals(internalSecret))
            return ResponseEntity.status(403).build();

        IngestionRun run = new IngestionRun();
        run.setSource(body.getOrDefault("source", "BAANKNET"));
        run.setWorkerVersion(body.get("workerVersion"));
        run = runRepo.save(run);
        return ResponseEntity.status(201).body(Map.of("runId", run.getId()));
    }

    // -------------------------------------------------------------------------
    // PATCH /api/v1/internal/ingestion-runs/{runId}  — close a run
    // -------------------------------------------------------------------------
    @PatchMapping("/internal/ingestion-runs/{runId}")
    @Transactional
    public ResponseEntity<?> closeRun(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret,
            @PathVariable UUID runId,
            @RequestBody Map<String, Object> body) {

        if (secret == null || !secret.equals(internalSecret))
            return ResponseEntity.status(403).build();

        return runRepo.findById(runId).map(run -> {
            run.setCompletedAt(OffsetDateTime.now());
            run.setStatus((String) body.get("status"));
            run.setRecordsFound(toInt(body.get("recordsFound")));
            run.setRecordsInserted(toInt(body.get("recordsInserted")));
            run.setRecordsUpdated(toInt(body.get("recordsUpdated")));
            run.setRecordsSkipped(toInt(body.get("recordsSkipped")));
            run.setErrorMessage((String) body.get("errorMessage"));

            // Persist field-level fill rates when provided
            @SuppressWarnings("unchecked")
            var fillRates = (java.util.Map<String, Object>) body.get("fillRates");
            if (fillRates != null) {
                Object adfr = fillRates.get("auctionDateFillRate");
                Object nufr = fillRates.get("noticeUrlFillRate");
                Object rer  = fillRates.get("reraExtractRate");
                if (adfr instanceof Number n) run.setAuctionDateFillRate(BigDecimal.valueOf(n.doubleValue()));
                if (nufr instanceof Number n) run.setNoticeUrlFillRate(BigDecimal.valueOf(n.doubleValue()));
                if (rer  instanceof Number n) run.setReraExtractRate(BigDecimal.valueOf(n.doubleValue()));
            }

            // Only trigger stale-listing sweep when run was fully successful
            // (PARTIAL_ABORTED means the circuit breaker fired — skip sweep)
            @SuppressWarnings("unchecked")
            List<String> seenIds = (List<String>) body.get("seenPropertyIds");
            String status = run.getStatus();
            boolean sweepAllowed = seenIds != null && !seenIds.isEmpty()
                    && "SUCCESS".equals(status);
            if (sweepAllowed) {
                // seenIds covers every listing scanned, including unchanged ones
                // the worker no longer POSTs, so reset their counters first.
                auctionRepo.markSeen(run.getSource(), seenIds);
                auctionRepo.markConsecutiveMisses(run.getSource(), seenIds);
            }

            runRepo.save(run);
            return ResponseEntity.ok(Map.of("runId", runId, "status", run.getStatus()));
        }).orElse(ResponseEntity.notFound().build());
    }

    // -------------------------------------------------------------------------
    // GET /api/v1/internal/source-records/hashes?source=BAANKNET
    // Stored content hashes, so the worker can skip unchanged listings.
    // -------------------------------------------------------------------------
    @GetMapping("/internal/source-records/hashes")
    public ResponseEntity<?> knownHashes(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret,
            @RequestParam(defaultValue = "BAANKNET") String source) {

        if (secret == null || !secret.equals(internalSecret))
            return ResponseEntity.status(403).build();

        return ResponseEntity.ok(sourceRecordRepo.findContentHashesBySource(source));
    }

    // -------------------------------------------------------------------------
    // GET /api/v1/internal/ingestion-runs/last-healthy
    // Returns recordsFound from the most recent SUCCESS run for a source.
    // Used by the worker circuit breaker.
    // -------------------------------------------------------------------------
    @GetMapping("/internal/ingestion-runs/last-healthy")
    public ResponseEntity<?> lastHealthyRun(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret,
            @RequestParam(defaultValue = "BAANKNET") String source) {

        if (secret == null || !secret.equals(internalSecret))
            return ResponseEntity.status(403).build();

        return runRepo.findLastSuccessfulRun(source)
                .map(run -> ResponseEntity.ok(Map.of(
                        "source",       run.getSource(),
                        "recordsFound", run.getRecordsFound(),
                        "startedAt",    run.getStartedAt().toString())))
                .orElse(ResponseEntity.ok(Map.of("source", source, "recordsFound", 0)));
    }

    // -------------------------------------------------------------------------
    // GET /api/v1/auctions  — paginated dashboard query
    // -------------------------------------------------------------------------
    @GetMapping("/auctions")
    public ResponseEntity<?> listAuctions(
            @RequestParam(required = false) String submarket,
            @RequestParam(required = false) String district,
            @RequestParam(required = false) Long minPrice,
            @RequestParam(required = false) Long maxPrice,
            @RequestParam(required = false) String locality,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {

        var pageable = org.springframework.data.domain.PageRequest.of(page, size);
        var result = auctionRepo.findForDashboard(
                submarket, district, minPrice, maxPrice, locality, status, pageable);
        return ResponseEntity.ok(new PageResponse<>(result));
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private void applyFields(Auction a, AuctionIngestRequest req) {
        if (req.getTitle()          != null) a.setTitle(req.getTitle());
        if (req.getLocality()       != null) a.setLocality(req.getLocality());
        if (req.getDistrict()       != null) a.setDistrict(req.getDistrict());
        if (req.getSubmarket()      != null) a.setSubmarket(req.getSubmarket());
        if (req.getBankName()       != null) a.setBankName(req.getBankName());
        if (req.getPropertyType()   != null) a.setPropertyType(req.getPropertyType());
        if (req.getPropertySubType()!= null) a.setPropertySubType(req.getPropertySubType());
        if (req.getFullAddress()    != null) a.setFullAddress(req.getFullAddress());
        if (req.getPincode()        != null) a.setPincode(req.getPincode());
        if (req.getReservePrice()   != null) a.setReservePrice(req.getReservePrice());
        if (req.getEmdAmount()      != null) a.setEmdAmount(req.getEmdAmount());
        if (req.getAreaSqft()       != null) a.setAreaSqft(BigDecimal.valueOf(req.getAreaSqft()));
        if (req.getBuiltUpAreaSqft()!= null) a.setBuiltUpAreaSqft(BigDecimal.valueOf(req.getBuiltUpAreaSqft()));
        if (req.getAuctionStartDate()!= null) a.setAuctionDate(parseDate(req.getAuctionStartDate()));
        if (req.getAuctionEndDate() != null) a.setAuctionEndDate(parseDate(req.getAuctionEndDate()));
        if (req.getEmdLastDate()    != null) a.setEmdDeadline(parseDate(req.getEmdLastDate()));
        if (req.getInspectionStart()!= null) a.setInspectionStart(parseDate(req.getInspectionStart()));
        if (req.getInspectionEnd()  != null) a.setInspectionEnd(parseDate(req.getInspectionEnd()));
        if (req.getPossessionType() != null) a.setPossessionType(req.getPossessionType());
        if (req.getTypeOfAction()   != null) a.setTypeOfAction(req.getTypeOfAction());
        if (req.getReraRegistered() != null) a.setReraRegistered(req.getReraRegistered());
        if (req.getReraNumber()     != null) a.setReraNumber(req.getReraNumber());
        if (req.getBorrowerName()   != null) a.setBorrowerName(req.getBorrowerName());
        if (req.getLegalEncumbrances()!=null) a.setLegalEncumbrances(req.getLegalEncumbrances());
        if (req.getRawNoticeUrl()   != null) a.setSourceUrl(req.getRawNoticeUrl());
        if (req.getImageUrls()      != null) a.setImageUrls(req.getImageUrls());
        if (req.getAiInsights()     != null) {
            a.setAiInsights(req.getAiInsights());
            // Pull top-level AI fields out of the JSONB blob for indexed columns
            var insights = req.getAiInsights();
            Object ri = insights.get("riskIndex");
            if (ri instanceof Number n) {
                double score = n.doubleValue();
                a.setRiskScore(BigDecimal.valueOf(score));
                a.setRiskLevel(score >= 55 ? "HIGH" : score >= 25 ? "MEDIUM" : "LOW");
            }
            Object summary = insights.get("summary");
            if (summary instanceof String s) a.setAiSummary(s);
        }
    }

    /** The fields rag.py embeds (EMBED_FIELDS). Keep the two lists in sync. */
    private static String embedKey(Auction a) {
        return String.join("|",
                String.valueOf(a.getPropertyType()),
                String.valueOf(a.getPropertySubType()),
                // Case-insensitive: title-casing "bandra east" must not cost a re-embed.
                a.getLocality() == null ? "null" : a.getLocality().trim().toLowerCase(),
                String.valueOf(a.getSubmarket()),
                String.valueOf(a.getBankName()),
                String.valueOf(a.getReservePrice()),
                a.getAreaSqft() == null ? "null" : a.getAreaSqft().stripTrailingZeros().toPlainString(),
                String.valueOf(a.getPossessionType()));
    }

    private String deriveListingStatus(Auction a) {
        OffsetDateTime now = OffsetDateTime.now();
        if (a.getAuctionDate() == null) return "UNKNOWN";
        if (a.getAuctionDate().isAfter(now)) return "UPCOMING";
        if (a.getAuctionEndDate() != null && a.getAuctionEndDate().isAfter(now)) return "LIVE";
        return "CLOSED";
    }

    private OffsetDateTime parseDate(String raw) {
        if (raw == null) return null;
        try {
            return OffsetDateTime.parse(raw);
        } catch (DateTimeParseException e) {
            try {
                return LocalDateTime.parse(raw)
                        .atZone(ZoneId.of("Asia/Kolkata"))
                        .toOffsetDateTime();
            } catch (DateTimeParseException e2) {
                return null;
            }
        }
    }

    private int toInt(Object v) {
        if (v == null) return 0;
        if (v instanceof Number n) return n.intValue();
        try { return Integer.parseInt(v.toString()); } catch (NumberFormatException e) { return 0; }
    }

    record PageResponse<T>(
            java.util.List<T> content,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {
        PageResponse(org.springframework.data.domain.Page<T> p) {
            this(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
        }
    }
}
