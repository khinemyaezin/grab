UPDATE product
SET listing_condition = 'NEW'
WHERE listing_condition IS NULL OR BTRIM(listing_condition) = '';

ALTER TABLE product
    ALTER COLUMN listing_condition SET DEFAULT 'NEW',
    ALTER COLUMN listing_condition SET NOT NULL;

ALTER TABLE product
    ADD CONSTRAINT ck_product_listing_condition
        CHECK (listing_condition IN ('NEW', 'USED', 'REFURBISHED'));

ALTER TABLE product
    ADD COLUMN condition_note VARCHAR(500);

ALTER TABLE product_variant
    ADD COLUMN barcode VARCHAR(32);

CREATE INDEX idx_product_variant_barcode
    ON product_variant (barcode)
    WHERE barcode IS NOT NULL;

UPDATE category
SET c2c_allowed = false
WHERE uuid IN (
    '00000000-0000-4000-8000-000000000026',
    '00000000-0000-4000-8000-000000000032',
    '00000000-0000-4000-8000-000000000033',
    '00000000-0000-4000-8000-000000000041'
);
