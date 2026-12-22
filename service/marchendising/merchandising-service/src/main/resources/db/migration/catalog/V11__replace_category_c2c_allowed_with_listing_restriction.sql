ALTER TABLE category
    ADD COLUMN listing_restriction VARCHAR(32) NOT NULL DEFAULT 'OPEN';

UPDATE category
SET listing_restriction = CASE
    WHEN c2c_allowed = false THEN 'RESTRICTED'
    ELSE 'OPEN'
END;

ALTER TABLE category
    ADD CONSTRAINT ck_category_listing_restriction
        CHECK (listing_restriction IN ('OPEN', 'RESTRICTED'));

ALTER TABLE category
    DROP COLUMN c2c_allowed;
