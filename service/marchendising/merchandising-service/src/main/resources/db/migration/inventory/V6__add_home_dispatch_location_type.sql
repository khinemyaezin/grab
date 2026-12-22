DO $$
DECLARE
    constraint_name text;
BEGIN
    SELECT tc.constraint_name
    INTO constraint_name
    FROM information_schema.table_constraints tc
    JOIN information_schema.check_constraints cc
      ON tc.constraint_name = cc.constraint_name
     AND tc.table_schema = cc.constraint_schema
    WHERE tc.table_schema = current_schema()
      AND tc.table_name = 'location'
      AND tc.constraint_type = 'CHECK'
      AND cc.check_clause LIKE '%WAREHOUSE%';

    IF constraint_name IS NOT NULL THEN
        EXECUTE format('ALTER TABLE location DROP CONSTRAINT %I', constraint_name);
    END IF;
END $$;

ALTER TABLE location
    ADD CONSTRAINT ck_location_type
        CHECK (type IN ('WAREHOUSE', 'STORE', 'HOME_DISPATCH'));

CREATE INDEX IF NOT EXISTS idx_location_merchant_type
    ON location (merchant_id, type);
