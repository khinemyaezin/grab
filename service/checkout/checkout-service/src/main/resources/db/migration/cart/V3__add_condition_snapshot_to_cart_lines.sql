ALTER TABLE cart_lines
    ADD COLUMN item_condition varchar(32) NOT NULL DEFAULT 'NEW',
    ADD COLUMN condition_note varchar(500),
    ADD COLUMN barcode varchar(32);

ALTER TABLE cart_lines
    ADD CONSTRAINT ck_cart_lines_item_condition
        CHECK (item_condition IN ('NEW', 'USED', 'REFURBISHED'));
