package com.mumbaiauction;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * GET /api/v1/auctions/search?q=2BHK in Thane under 80 lakh
 *
 * Semantic search over the listing embeddings written by rag.py. Costs one
 * Gemini embedding call per new question (repeats are cached). Returns the
 * same page shape as GET /api/v1/auctions so the dashboard table renders it
 * unchanged.
 */
@CrossOrigin(origins = "${allowed.cors.origin}", allowedHeaders = "*",
        methods = {RequestMethod.GET, RequestMethod.OPTIONS})
@RestController
@RequestMapping("/api/v1")
public class AuctionSearchController {

    private static final int MAX_QUERY_LENGTH = 200;
    private static final int MAX_LIMIT = 50;

    // "under 80 lakh", "below ₹1.5 crore", "less than 90L", "upto 50 lacs"
    private static final Pattern MAX_PRICE = Pattern.compile(
            "(?:under|below|less than|upto|up to|within|max(?:imum)?|<)\\s*" +
            "(?:rs\\.?|₹|inr)?\\s*([\\d][\\d,]*(?:\\.\\d+)?)\\s*" +
            "(crores?|cr|lakhs?|lacs?|lac|l|k)?\\b",
            Pattern.CASE_INSENSITIVE);

    private final AuctionRepository auctionRepo;
    private final GeminiEmbeddingClient embeddings;

    public AuctionSearchController(AuctionRepository auctionRepo, GeminiEmbeddingClient embeddings) {
        this.auctionRepo = auctionRepo;
        this.embeddings = embeddings;
    }

    @GetMapping("/auctions/search")
    public ResponseEntity<?> search(
            @RequestParam("q") String query,
            @RequestParam(required = false) String submarket,
            @RequestParam(required = false) Long maxPrice,
            @RequestParam(defaultValue = "20") int limit) {

        String q = query == null ? "" : query.trim();
        if (q.length() < 2) {
            return ResponseEntity.badRequest().body(Map.of("message", "Type at least 2 characters."));
        }
        if (q.length() > MAX_QUERY_LENGTH) {
            return ResponseEntity.badRequest().body(Map.of("message",
                    "Questions are limited to " + MAX_QUERY_LENGTH + " characters."));
        }
        int k = Math.max(1, Math.min(limit, MAX_LIMIT));

        // Embeddings compare numbers badly, so a price phrase becomes a hard filter.
        Long parsedMax = parseMaxPrice(q);
        // Plain ifs on purpose: a ternary mixing Long with Math.min's primitive
        // long unboxes a null parsedMax and throws NullPointerException.
        Long effectiveMax;
        if (maxPrice == null) {
            effectiveMax = parsedMax;
        } else if (parsedMax == null) {
            effectiveMax = maxPrice;
        } else {
            effectiveMax = Math.min(maxPrice, parsedMax);
        }
        String area = (submarket == null || submarket.isBlank() || "ALL".equals(submarket)) ? null : submarket;

        float[] vec;
        try {
            vec = embeddings.embed(q);
        } catch (GeminiEmbeddingClient.EmbeddingUnavailableException e) {
            return ResponseEntity.status(503).body(Map.of("message", e.getMessage()));
        }

        List<String> ids = auctionRepo.semanticSearchIds(
                GeminiEmbeddingClient.toVectorLiteral(vec), effectiveMax, area, k);

        // findAllById loses the similarity order; restore it.
        List<UUID> uuids = ids.stream().map(UUID::fromString).toList();
        Map<UUID, Auction> byId = auctionRepo.findAllById(uuids).stream()
                .collect(Collectors.toMap(Auction::getId, Function.identity()));
        List<Auction> ordered = uuids.stream().map(byId::get).filter(a -> a != null).toList();

        Map<String, Object> body = new HashMap<>();
        body.put("content", ordered);
        body.put("page", 0);
        body.put("size", ordered.size());
        body.put("totalElements", ordered.size());
        body.put("totalPages", 1);
        body.put("query", q);
        body.put("appliedMaxPrice", effectiveMax);
        return ResponseEntity.ok(body);
    }

    /** "under 80 lakh" -> 8_000_000. Returns null when the question has no price limit. */
    static Long parseMaxPrice(String q) {
        Matcher m = MAX_PRICE.matcher(q);
        if (!m.find()) return null;
        double n;
        try {
            n = Double.parseDouble(m.group(1).replace(",", ""));
        } catch (NumberFormatException e) {
            return null;
        }
        String unit = m.group(2) == null ? "" : m.group(2).toLowerCase();
        double rupees;
        if (unit.startsWith("cr")) rupees = n * 10_000_000;
        else if (unit.startsWith("l")) rupees = n * 100_000;   // lakh, lac, l
        else if (unit.equals("k")) rupees = n * 1_000;
        else if (n >= 100_000) rupees = n;                     // plain rupees
        else return null;                                      // "under 3" is ambiguous
        return Math.round(rupees);
    }
}
