CREATE TABLE discovery_merchant_profile (
    merchant_id varchar(255) primary key,
    seller_type varchar(64) not null,
    updated_at timestamp(6) with time zone not null
);
