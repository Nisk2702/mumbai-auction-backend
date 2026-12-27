package com.mumbaiauction;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Records every worker run so you can audit whether the pipeline is healthy.
 * The worker opens a run at start and closes it at end, regardless of outcome.
 */
@Entity
@Table(name = "ingestion_runs")
public class IngestionRun {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String source;              // IBAPI | BAANKNET

    @Column(name = "started_at", nullable = false)
    private OffsetDateTime startedAt = OffsetDateTime.now();

    @Column(name = "completed_at")
    private OffsetDateTime completedAt;

    private String status;              // SUCCESS | PARTIAL | FAILED

    @Column(name = "records_found", nullable = false)
    private int recordsFound = 0;

    @Column(name = "records_inserted", nullable = false)
    private int recordsInserted = 0;

    @Column(name = "records_updated", nullable = false)
    private int recordsUpdated = 0;

    @Column(name = "records_skipped", nullable = false)
    private int recordsSkipped = 0;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "worker_version")
    private String workerVersion;

    @Column(name = "auction_date_fill_rate", precision = 5, scale = 3)
    private java.math.BigDecimal auctionDateFillRate;

    @Column(name = "notice_url_fill_rate", precision = 5, scale = 3)
    private java.math.BigDecimal noticeUrlFillRate;

    @Column(name = "rera_extract_rate", precision = 5, scale = 3)
    private java.math.BigDecimal reraExtractRate;

    // ---- Getters & Setters ------------------------------------------------

    public UUID getId() { return id; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public OffsetDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(OffsetDateTime startedAt) { this.startedAt = startedAt; }

    public OffsetDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(OffsetDateTime completedAt) { this.completedAt = completedAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getRecordsFound() { return recordsFound; }
    public void setRecordsFound(int recordsFound) { this.recordsFound = recordsFound; }

    public int getRecordsInserted() { return recordsInserted; }
    public void setRecordsInserted(int recordsInserted) { this.recordsInserted = recordsInserted; }

    public int getRecordsUpdated() { return recordsUpdated; }
    public void setRecordsUpdated(int recordsUpdated) { this.recordsUpdated = recordsUpdated; }

    public int getRecordsSkipped() { return recordsSkipped; }
    public void setRecordsSkipped(int recordsSkipped) { this.recordsSkipped = recordsSkipped; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public String getWorkerVersion() { return workerVersion; }
    public void setWorkerVersion(String workerVersion) { this.workerVersion = workerVersion; }

    public java.math.BigDecimal getAuctionDateFillRate() { return auctionDateFillRate; }
    public void setAuctionDateFillRate(java.math.BigDecimal v) { this.auctionDateFillRate = v; }

    public java.math.BigDecimal getNoticeUrlFillRate() { return noticeUrlFillRate; }
    public void setNoticeUrlFillRate(java.math.BigDecimal v) { this.noticeUrlFillRate = v; }

    public java.math.BigDecimal getReraExtractRate() { return reraExtractRate; }
    public void setReraExtractRate(java.math.BigDecimal v) { this.reraExtractRate = v; }
}
