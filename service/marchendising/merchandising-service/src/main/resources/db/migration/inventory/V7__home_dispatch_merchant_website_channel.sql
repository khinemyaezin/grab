CREATE TABLE IF NOT EXISTS inventory_merchant_website_channel (
    merchant_id VARCHAR(255) PRIMARY KEY,
    sales_channel_id VARCHAR(255) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
