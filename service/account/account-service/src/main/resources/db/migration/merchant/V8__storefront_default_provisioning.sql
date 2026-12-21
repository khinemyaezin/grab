ALTER TABLE storefronts
    ADD COLUMN is_default boolean NOT NULL DEFAULT false;

CREATE UNIQUE INDEX uq_storefronts_default_merchant
    ON storefronts (merchant_id)
    WHERE is_default = true;

