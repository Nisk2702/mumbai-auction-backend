-- =============================================================================
-- Mumbai Auction Portal — Supabase / PostgreSQL schema
-- Run this once in the Supabase SQL editor.
-- Safe to re-run: all statements use IF NOT EXISTS / OR REPLACE.
-- =============================================================================

-- ---------------------------------------------------------------------------
-- ENUMs
-- ---------------------------------------------------------------------------
DO $$ BEGIN
  CREATE TYPE listing_status AS ENUM (
    'UPCOMING', 'LIVE', 'CLOSED', 'WITHDRAWN', 'NOT_SEEN', 'UNKNOWN'
  );
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
  CREATE TYPE risk_level AS ENUM ('LOW', 'MEDIUM', 'HIGH');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
  CREATE TYPE ingestion_status AS ENUM ('SUCCESS', 'PARTIAL', 'PARTIAL_ABORTED', 'FAILED');
EXCEPTION WHEN duplicate_object THEN
  -- Add PARTIAL_ABORTED if upgrading existing enum
  BEGIN
    ALTER TYPE ingestion_status ADD VALUE IF NOT EXISTS 'PARTIAL_ABORTED';
  EXCEPTION WHEN others THEN NULL; END;
END $$;

DO $$ BEGIN
  CREATE TYPE data_source AS ENUM ('IBAPI', 'BAANKNET');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- ---------------------------------------------------------------------------
-- TABLE 1: auctions
-- The canonical table the frontend reads.
-- One row per real-world property, regardless of how many portals list it.
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS auctions (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    -- Source tracking (which portal first found this, and its ID there)
    source              data_source         NOT NULL,
    source_property_id  TEXT                NOT NULL,

    -- Property identity
    title               TEXT,
    property_type       TEXT                NOT NULL,   -- RESIDENTIAL / COMMERCIAL / AGRICULTURAL / INDUSTRIAL / OTHERS
    property_sub_type   TEXT,                           -- Flat / Office / Plot etc.

    -- Geography
    state               TEXT                NOT NULL DEFAULT 'Maharashtra',
    district            TEXT,                           -- Mumbai Suburban / Thane / Raigad
    submarket           TEXT,                           -- SOUTH_MUMBAI / WESTERN_SUBURBS / CENTRAL_MUMBAI
    locality            TEXT,
    full_address        TEXT,
    pincode             TEXT,

    -- Auction economics (always numeric — never stored as strings)
    reserve_price       BIGINT              NOT NULL,
    emd_amount          BIGINT,
    area_sqft           NUMERIC(12, 2),
    built_up_area_sqft  NUMERIC(12, 2),

    -- Key dates
    auction_date        TIMESTAMPTZ,                    -- start of the auction window
    auction_end_date    TIMESTAMPTZ,
    emd_deadline        TIMESTAMPTZ,
    inspection_start    TIMESTAMPTZ,
    inspection_end      TIMESTAMPTZ,

    -- Descriptive fields
    bank_name           TEXT,
    possession_type     TEXT,                           -- Physical / Symbolic / Other
    type_of_action      TEXT,                           -- Under SARFAESI / Under DRT / Others
    rera_registered     BOOLEAN             NOT NULL DEFAULT FALSE,
    rera_number         TEXT,
    borrower_name       TEXT,
    legal_encumbrances  TEXT,
    source_url          TEXT,
    image_urls          JSONB               DEFAULT '[]',

    -- AI enrichment
    ai_summary          TEXT,
    risk_score          NUMERIC(5, 2),
    risk_level          risk_level,
    ai_insights         JSONB               DEFAULT '{}',

    -- Lifecycle
    listing_status      listing_status      NOT NULL DEFAULT 'UNKNOWN',
    consecutive_misses  SMALLINT            NOT NULL DEFAULT 0,
    -- consecutive_misses: incremented each run where the listing is absent from
    -- source; reset to 0 when found again. Only mark NOT_SEEN after >= 3 misses.

    -- Timestamps
    first_seen_at       TIMESTAMPTZ         NOT NULL DEFAULT NOW(),
    last_seen_at        TIMESTAMPTZ         NOT NULL DEFAULT NOW(),
    created_at          TIMESTAMPTZ         NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ         NOT NULL DEFAULT NOW(),

    -- Uniqueness: one canonical row per (source, source_property_id).
    -- Cross-source deduplication is handled in application logic, not here.
    CONSTRAINT uq_auctions_source_id UNIQUE (source, source_property_id)
);

-- Indexes the frontend query uses
CREATE INDEX IF NOT EXISTS idx_auctions_submarket        ON auctions (submarket);
CREATE INDEX IF NOT EXISTS idx_auctions_district         ON auctions (district);
CREATE INDEX IF NOT EXISTS idx_auctions_reserve_price    ON auctions (reserve_price);
CREATE INDEX IF NOT EXISTS idx_auctions_auction_date     ON auctions (auction_date);
CREATE INDEX IF NOT EXISTS idx_auctions_listing_status   ON auctions (listing_status);
CREATE INDEX IF NOT EXISTS idx_auctions_locality_trgm    ON auctions USING GIN (locality gin_trgm_ops);

-- Auto-update updated_at on every row change
CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN NEW.updated_at = NOW(); RETURN NEW; END $$;

DROP TRIGGER IF EXISTS trg_auctions_updated_at ON auctions;
CREATE TRIGGER trg_auctions_updated_at
    BEFORE UPDATE ON auctions
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ---------------------------------------------------------------------------
-- TABLE 2: ingestion_runs
-- One row per worker run per source. Lets you audit whether the agent
-- is actually working and catch partial / failed runs before they silently
-- corrupt data.
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS ingestion_runs (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source                   data_source         NOT NULL,
    started_at               TIMESTAMPTZ         NOT NULL DEFAULT NOW(),
    completed_at             TIMESTAMPTZ,
    status                   ingestion_status,
    records_found            INTEGER             NOT NULL DEFAULT 0,
    records_inserted         INTEGER             NOT NULL DEFAULT 0,
    records_updated          INTEGER             NOT NULL DEFAULT 0,
    records_skipped          INTEGER             NOT NULL DEFAULT 0,
    error_message            TEXT,
    worker_version           TEXT,
    -- Field-level fill rates (populated by the worker on close)
    auction_date_fill_rate   NUMERIC(5,3),   -- fraction 0.0–1.0
    notice_url_fill_rate     NUMERIC(5,3),
    rera_extract_rate        NUMERIC(5,3)
);

CREATE INDEX IF NOT EXISTS idx_ingestion_runs_source_started
    ON ingestion_runs (source, started_at DESC);

-- ---------------------------------------------------------------------------
-- TABLE 4: failed_enrichments (DLQ)
-- Listings where Gemini timed out or produced invalid JSON.
-- The next run can retry these without re-scraping BaankNet.
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS failed_enrichments (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source              data_source     NOT NULL,
    source_property_id  TEXT            NOT NULL,
    raw_text            TEXT,
    error_message       TEXT,
    retry_count         SMALLINT        NOT NULL DEFAULT 0,
    last_attempted_at   TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    resolved_at         TIMESTAMPTZ,    -- set when successfully enriched on retry

    CONSTRAINT uq_failed_enrichments UNIQUE (source, source_property_id)
);

CREATE INDEX IF NOT EXISTS idx_failed_enrichments_unresolved
    ON failed_enrichments (source, resolved_at)
    WHERE resolved_at IS NULL;

-- ---------------------------------------------------------------------------
-- TABLE 3: auction_source_records
-- Preserves the raw payload from every portal, keyed per source.
-- Useful when the same property appears on multiple portals with different
-- details, or when you need to re-derive fields from the original data.
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS auction_source_records (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    auction_id          UUID REFERENCES auctions (id) ON DELETE CASCADE,
    source              data_source         NOT NULL,
    source_property_id  TEXT                NOT NULL,
    source_url          TEXT,
    raw_payload         JSONB               NOT NULL DEFAULT '{}',
    content_hash        TEXT,               -- SHA-256 of mutable fields; used to skip unchanged records
    first_seen_at       TIMESTAMPTZ         NOT NULL DEFAULT NOW(),
    last_seen_at        TIMESTAMPTZ         NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_source_records_source_id UNIQUE (source, source_property_id)
);

CREATE INDEX IF NOT EXISTS idx_source_records_auction_id
    ON auction_source_records (auction_id);
CREATE INDEX IF NOT EXISTS idx_source_records_content_hash
    ON auction_source_records (content_hash);

-- ---------------------------------------------------------------------------
-- Backward-compatibility view
-- The existing Spring Boot backend and frontend query "auction_properties".
-- This view makes the new schema invisible to them until you migrate the
-- backend code, so both can run simultaneously during the transition.
-- ---------------------------------------------------------------------------
CREATE OR REPLACE VIEW auction_properties AS
SELECT
    -- Legacy integer id: use a stable hash of the UUID so existing ORDER BY id still works
    ('x' || substr(id::text, 1, 8))::bit(32)::int   AS id,
    source_property_id                               AS property_id,
    locality,
    submarket,
    bank_name                                        AS bank_name,
    reserve_price,
    emd_amount,
    emd_deadline                                     AS emd_last_date,
    auction_date                                     AS auction_start_date,
    auction_end_date,
    property_type,
    rera_registered,
    rera_number,
    legal_encumbrances,
    source_url                                       AS raw_notice_url,
    ai_insights,
    created_at
FROM auctions;
