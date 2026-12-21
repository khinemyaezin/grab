ALTER TABLE storefronts
    ADD COLUMN bio VARCHAR(500),
    ADD COLUMN logo_storage_key VARCHAR(512),
    ADD COLUMN logo_url VARCHAR(1024),
    ADD COLUMN banner_storage_key VARCHAR(512),
    ADD COLUMN banner_url VARCHAR(1024);

CREATE TABLE storefront_slug_cooldowns (
    slug VARCHAR(255) PRIMARY KEY,
    storefront_id BIGINT NOT NULL REFERENCES storefronts(id) ON DELETE CASCADE,
    storefront_uuid VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_storefront_slug_cooldowns_expires_at ON storefront_slug_cooldowns (expires_at);
CREATE INDEX idx_storefront_slug_cooldowns_storefront_uuid ON storefront_slug_cooldowns (storefront_uuid);
