-- Esquema del módulo de Clasificados (Minimarketplace).

CREATE TABLE classified_listing (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    seller_id UUID NOT NULL REFERENCES app_user(id),
    title VARCHAR(150) NOT NULL,
    description TEXT NOT NULL,
    category VARCHAR(40) NOT NULL,
    price NUMERIC(10, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_classified_listing_title CHECK (char_length(trim(title)) BETWEEN 3 AND 150),
    CONSTRAINT ck_classified_listing_description CHECK (char_length(trim(description)) BETWEEN 10 AND 4000),
    CONSTRAINT ck_classified_listing_category CHECK (
        category IN ('BOOKS', 'ELECTRONICS', 'SUPPLIES', 'CLOTHING', 'SERVICES', 'OTHER')
    ),
    CONSTRAINT ck_classified_listing_price CHECK (price >= 0),
    CONSTRAINT ck_classified_listing_status CHECK (status IN ('ACTIVE', 'PAUSED', 'SOLD', 'DELETED'))
);

CREATE INDEX idx_classified_listing_seller_created
    ON classified_listing (seller_id, created_at DESC);

CREATE INDEX idx_classified_listing_status_category_created
    ON classified_listing (status, category, created_at DESC);

CREATE TABLE classified_image (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    listing_id UUID NOT NULL REFERENCES classified_listing(id) ON DELETE CASCADE,
    storage_key VARCHAR(255) NOT NULL UNIQUE,
    original_filename VARCHAR(255),
    content_type VARCHAR(100) NOT NULL,
    size_bytes BIGINT NOT NULL,
    display_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_classified_image_size CHECK (size_bytes > 0)
);

CREATE INDEX idx_classified_image_listing_order
    ON classified_image (listing_id, display_order, created_at);
