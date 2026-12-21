DO $$
DECLARE
    constraint_name text;
BEGIN
    SELECT tc.constraint_name
    INTO constraint_name
    FROM information_schema.table_constraints tc
    JOIN information_schema.key_column_usage kcu
      ON tc.constraint_name = kcu.constraint_name
     AND tc.table_schema = kcu.table_schema
    WHERE tc.table_schema = current_schema()
      AND tc.table_name = 'product'
      AND tc.constraint_type = 'UNIQUE'
    GROUP BY tc.constraint_name
    HAVING count(*) = 1 AND max(kcu.column_name) = 'slug';

    IF constraint_name IS NOT NULL THEN
        EXECUTE format('ALTER TABLE product DROP CONSTRAINT %I', constraint_name);
    END IF;
END $$;

ALTER TABLE product
    ADD CONSTRAINT uq_product_merchant_slug UNIQUE (merchant_id, slug);

ALTER TABLE product_variant
    DROP CONSTRAINT IF EXISTS uq_product_variant_merchant_sku;

CREATE UNIQUE INDEX uq_product_variant_merchant_sku_ci
    ON product_variant (merchant_id, LOWER(BTRIM(sku)));

ALTER TABLE product_description
    ALTER COLUMN description TYPE TEXT;

ALTER TABLE product_variant_description
    ALTER COLUMN description TYPE TEXT;

ALTER TABLE product
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE product_variant
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
