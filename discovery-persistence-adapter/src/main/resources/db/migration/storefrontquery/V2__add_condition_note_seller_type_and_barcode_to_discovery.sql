ALTER TABLE discovery_product
    ADD COLUMN listing_condition varchar(32) NOT NULL DEFAULT 'NEW',
    ADD COLUMN condition_note varchar(500),
    ADD COLUMN seller_type varchar(64);

ALTER TABLE discovery_product
    ADD CONSTRAINT ck_discovery_product_condition
        CHECK (listing_condition IN ('NEW', 'USED', 'REFURBISHED'));

CREATE INDEX idx_discovery_product_channel_condition
    ON discovery_product (sales_channel_id, listing_condition);

ALTER TABLE discovery_product_variant
    ADD COLUMN barcode varchar(32);

CREATE INDEX idx_discovery_variant_barcode
    ON discovery_product_variant (barcode)
    WHERE barcode IS NOT NULL;
