CREATE TABLE oauth2_rotated_id_token (
    digest char(64) PRIMARY KEY,
    authorization_id varchar(100) NOT NULL REFERENCES oauth2_authorization(id) ON DELETE CASCADE,
    recorded_at timestamptz DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX idx_oauth2_rotated_id_token_auth ON oauth2_rotated_id_token (authorization_id);
