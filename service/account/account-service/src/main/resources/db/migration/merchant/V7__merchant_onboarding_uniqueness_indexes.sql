CREATE UNIQUE INDEX IF NOT EXISTS uk_merchant_open_application_per_track
    ON merchant_accounts (applicant_user_id, merchant_type)
    WHERE status IN ('DRAFT', 'PENDING_REVIEW', 'CHANGES_REQUESTED', 'ACTIVE', 'SUSPENDED');

CREATE UNIQUE INDEX IF NOT EXISTS uk_merchant_active_registration
    ON merchant_accounts (registration_country_code, registration_number)
    WHERE registration_country_code IS NOT NULL
      AND registration_number IS NOT NULL
      AND status NOT IN ('REJECTED', 'CLOSED');
