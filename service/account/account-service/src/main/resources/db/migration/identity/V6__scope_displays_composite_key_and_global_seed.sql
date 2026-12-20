DELETE FROM scope_displays WHERE scope_key IS NULL;

ALTER TABLE scope_displays
    ALTER COLUMN scope_key SET NOT NULL;

ALTER TABLE scope_displays
    DROP CONSTRAINT IF EXISTS uk_scope_display_id;

ALTER TABLE scope_displays
    ADD CONSTRAINT uk_scope_display_scope UNIQUE (scope_key, scope_id);

CREATE INDEX IF NOT EXISTS idx_scope_display_scope_id
    ON scope_displays (scope_id);

INSERT INTO scope_displays (scope_key, scope_id, title, subtitle, source_revision, row_version)
VALUES ('global', '*', 'Platform Global', NULL, 0, 0)
ON CONFLICT (scope_key, scope_id) DO NOTHING;
