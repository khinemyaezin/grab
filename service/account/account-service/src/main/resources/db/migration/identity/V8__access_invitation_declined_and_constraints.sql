DO $$
DECLARE
    v_constraint text;
BEGIN
    FOR v_constraint IN
        SELECT con.conname
        FROM pg_constraint con
        JOIN pg_class rel ON rel.oid = con.conrelid
        JOIN pg_namespace nsp ON nsp.oid = rel.relnamespace
        WHERE nsp.nspname = current_schema()
          AND rel.relname = 'access_invitations'
          AND con.contype = 'c'
          AND pg_get_constraintdef(con.oid) LIKE '%status%'
    LOOP
        EXECUTE format('ALTER TABLE access_invitations DROP CONSTRAINT %I', v_constraint);
    END LOOP;
END $$;

ALTER TABLE access_invitations
    ADD CONSTRAINT chk_access_invitations_status
    CHECK (status IN ('PENDING', 'ACCEPTED', 'CANCELLED', 'DECLINED', 'EXPIRED'));

CREATE UNIQUE INDEX IF NOT EXISTS uk_access_invitations_pending_email_scope
    ON access_invitations (invitee_email, scope_key, scope_id)
    WHERE status = 'PENDING';
