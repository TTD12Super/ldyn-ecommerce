-- Binary content remains private in object storage; these rows authorize its use.
CREATE TABLE product_certificates (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL REFERENCES products(id),
    laboratory VARCHAR(160) NOT NULL CHECK (length(trim(laboratory)) > 0),
    report_number VARCHAR(160) NOT NULL CHECK (length(trim(report_number)) > 0),
    issue_date DATE,
    verification_url VARCHAR(2048),
    verification_reference VARCHAR(240),
    reported_snapshot JSONB NOT NULL DEFAULT '{}' CHECK (jsonb_typeof(reported_snapshot) = 'object' AND octet_length(reported_snapshot::text) <= 8192),
    publicly_visible BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    UNIQUE(id, product_id)
);
CREATE INDEX ix_certificates_product ON product_certificates(product_id, created_at, id);

CREATE TABLE stored_objects (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL REFERENCES products(id),
    certificate_id UUID,
    zoom_media_id UUID,
    object_key VARCHAR(32) NOT NULL UNIQUE CHECK (object_key ~ '^[0-9a-f]{32}$'),
    purpose VARCHAR(24) NOT NULL CHECK (purpose IN ('PRODUCT_IMAGE','PRODUCT_ZOOM','PRODUCT_VIDEO','CERTIFICATE_IMAGE','CERTIFICATE_PDF')),
    state VARCHAR(8) NOT NULL DEFAULT 'PENDING' CHECK (state IN ('PENDING','READY','ABORTED')),
    declared_type VARCHAR(32) NOT NULL CHECK (declared_type IN ('image/png','image/jpeg','video/mp4','application/pdf')),
    declared_size BIGINT NOT NULL CHECK (declared_size > 0 AND declared_size <= 104857600),
    expected_checksum VARCHAR(64) CHECK (expected_checksum ~ '^[0-9a-f]{64}$'),
    content_type VARCHAR(32),
    size_bytes BIGINT CHECK (size_bytes > 0 AND size_bytes <= 104857600),
    checksum_sha256 VARCHAR(64) CHECK (checksum_sha256 ~ '^[0-9a-f]{64}$'),
    width_px INTEGER CHECK (width_px > 0),
    height_px INTEGER CHECK (height_px > 0),
    duration_ms BIGINT CHECK (duration_ms > 0),
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL CHECK (expires_at > created_at),
    finalized_at TIMESTAMPTZ,
    FOREIGN KEY(certificate_id, product_id) REFERENCES product_certificates(id, product_id),
    CHECK ((purpose IN ('CERTIFICATE_IMAGE','CERTIFICATE_PDF')) = (certificate_id IS NOT NULL)),
    CHECK (state <> 'READY' OR (content_type IS NOT NULL AND content_type = declared_type AND size_bytes = declared_size AND checksum_sha256 IS NOT NULL AND finalized_at IS NOT NULL)),
    UNIQUE(id, product_id),
    UNIQUE(id, certificate_id)
);
CREATE INDEX ix_objects_expiry ON stored_objects(state, expires_at);
CREATE INDEX ix_objects_product ON stored_objects(product_id);
CREATE TABLE product_media (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL REFERENCES products(id),
    kind VARCHAR(5) NOT NULL CHECK (kind IN ('IMAGE','VIDEO')),
    display_object_id UUID NOT NULL UNIQUE,
    zoom_object_id UUID UNIQUE,
    sort_order INTEGER NOT NULL CHECK (sort_order >= 0),
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    CHECK (kind = 'IMAGE' OR (zoom_object_id IS NULL AND NOT is_primary)),
    FOREIGN KEY(display_object_id, product_id) REFERENCES stored_objects(id, product_id),
    FOREIGN KEY(zoom_object_id, product_id) REFERENCES stored_objects(id, product_id),
    UNIQUE(product_id, sort_order) DEFERRABLE INITIALLY DEFERRED,
    UNIQUE(id, product_id)
);
CREATE UNIQUE INDEX uk_product_primary_image ON product_media(product_id) WHERE is_primary;
ALTER TABLE stored_objects ADD CONSTRAINT fk_zoom_owner FOREIGN KEY(zoom_media_id, product_id) REFERENCES product_media(id, product_id);
CREATE TABLE product_media_translations (
    media_id UUID NOT NULL REFERENCES product_media(id),
    locale VARCHAR(2) NOT NULL CHECK (locale IN ('vi','en')),
    alt_text VARCHAR(240) NOT NULL,
    PRIMARY KEY(media_id, locale)
);
CREATE TABLE certificate_attachments (
    id UUID PRIMARY KEY,
    certificate_id UUID NOT NULL REFERENCES product_certificates(id),
    object_id UUID NOT NULL UNIQUE,
    sort_order INTEGER NOT NULL CHECK (sort_order >= 0),
    publicly_visible BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    FOREIGN KEY(object_id, certificate_id) REFERENCES stored_objects(id, certificate_id),
    UNIQUE(certificate_id, sort_order) DEFERRABLE INITIALLY DEFERRED
);
