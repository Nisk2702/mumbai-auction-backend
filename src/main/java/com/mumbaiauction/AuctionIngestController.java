package com.mumbaiauction;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

@CrossOrigin(origins = "${allowed.cors.origin}", allowedHeaders = "*",
        methods = {RequestMethod.GET, RequestMethod.POST, RequestMethod.OPTIONS})
@RestController
@RequestMapping("/api/v1")
public class AuctionIngestController {

    private final AuctionPropertyRepository repository;

    @Value("${internal.auth.secret}")
    private String internalSecret;

    public AuctionIngestController(AuctionPropertyRepository repository) {
        this.repository = repository;
    }

    @PostMapping("/internal/auctions")
    public ResponseEntity<?> ingest(
            @RequestHeader(value = "X-Internal-Secret", required = false) String secret,
            @RequestBody AuctionIngestRequest req) {

        if (secret == null || !secret.equals(internalSecret))
            return ResponseEntity.status(403).build();

        AuctionProperty entity = new AuctionProperty();
        entity.setPropertyId(req.getPropertyId());
        entity.setLocality(req.getLocality());
        entity.setSubmarket(req.getSubmarket());
        entity.setBankName(req.getBankName());
        entity.setReservePrice(req.getReservePrice());
        entity.setEmdAmount(req.getEmdAmount());
        entity.setEmdLastDate(parseDate(req.getEmdLastDate()));
        entity.setAuctionStartDate(parseDate(req.getAuctionStartDate()));
        entity.setAuctionEndDate(parseDate(req.getAuctionEndDate()));
        entity.setPropertyType(req.getPropertyType());
        entity.setReraRegistered(req.getReraRegistered());
        entity.setReraNumber(req.getReraNumber());
        entity.setLegalEncumbrances(req.getLegalEncumbrances());
        entity.setRawNoticeUrl(req.getRawNoticeUrl());
        entity.setAiInsights(req.getAiInsights());
        entity.setCreatedAt(OffsetDateTime.now());

        repository.save(entity);
        return ResponseEntity.status(201).build();
    }

    @GetMapping("/auctions")
    public ResponseEntity<?> listAuctions(
            @RequestParam(required = false) String submarket,
            @RequestParam(required = false) Long minPrice,
            @RequestParam(required = false) Long maxPrice,
            @RequestParam(required = false) String locality,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        org.springframework.data.domain.Pageable pageable =
                org.springframework.data.domain.PageRequest.of(page, size);
        org.springframework.data.domain.Page<AuctionProperty> result =
                repository.findForDashboard(submarket, minPrice, maxPrice, locality, pageable);
        return ResponseEntity.ok(new PageResponse<>(result));
    }

    private OffsetDateTime parseDate(String raw) {
        if (raw == null) return null;
        try {
            return OffsetDateTime.parse(raw);
        } catch (DateTimeParseException e) {
            return LocalDateTime.parse(raw)
                    .atZone(ZoneId.of("Asia/Kolkata"))
                    .toOffsetDateTime();
        }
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
