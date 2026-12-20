ALTER TABLE roles
    ADD COLUMN IF NOT EXISTS scope_key varchar(255),
    ADD COLUMN IF NOT EXISTS scope_id varchar(255);

ALTER TABLE roles
    DROP CONSTRAINT IF EXISTS chk_roles_scope_pair;

ALTER TABLE roles
    ADD CONSTRAINT chk_roles_scope_pair
        CHECK ((scope_key IS NULL AND scope_id IS NULL) OR (scope_key IS NOT NULL AND scope_id IS NOT NULL));

DO $$
DECLARE
    v_constraint text;
BEGIN
    SELECT tc.constraint_name INTO v_constraint
    FROM information_schema.table_constraints tc
    JOIN information_schema.constraint_column_usage ccu
      ON tc.constraint_name = ccu.constraint_name
     AND tc.table_schema = ccu.table_schema
    WHERE tc.table_schema = current_schema()
      AND tc.table_name = 'roles'
      AND tc.constraint_type = 'UNIQUE'
      AND ccu.column_name = 'code';

    IF v_constraint IS NOT NULL THEN
        EXECUTE format('ALTER TABLE roles DROP CONSTRAINT %I', v_constraint);
    END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uk_roles_global_code
    ON roles (code)
    WHERE scope_key IS NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uk_roles_scoped_code
    ON roles (scope_key, scope_id, code)
    WHERE scope_key IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_roles_scope
    ON roles (scope_key, scope_id)
    WHERE scope_key IS NOT NULL;

ALTER TABLE access_assignments
    ADD COLUMN IF NOT EXISTS role_code varchar(255);

UPDATE access_assignments aa
SET role_code = r.code
FROM roles r
WHERE aa.role_id = r.id
  AND aa.role_code IS NULL;

ALTER TABLE access_assignments
    ALTER COLUMN role_code SET NOT NULL,
    ALTER COLUMN role_id DROP NOT NULL;

DO $$
DECLARE
    v_fk text;
BEGIN
    SELECT tc.constraint_name INTO v_fk
    FROM information_schema.table_constraints tc
    JOIN information_schema.key_column_usage kcu
      ON tc.constraint_name = kcu.constraint_name
     AND tc.table_schema = kcu.table_schema
    WHERE tc.table_schema = current_schema()
      AND tc.table_name = 'access_assignments'
      AND tc.constraint_type = 'FOREIGN KEY'
      AND kcu.column_name = 'role_id';

    IF v_fk IS NOT NULL THEN
        EXECUTE format('ALTER TABLE access_assignments DROP CONSTRAINT %I', v_fk);
    END IF;
END $$;

ALTER TABLE access_assignments
    ADD CONSTRAINT fk_access_assignments_role_id
        FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE SET NULL;

ALTER TABLE access_invitations
    ADD COLUMN IF NOT EXISTS role_code varchar(255);

UPDATE access_invitations ai
SET role_code = r.code
FROM roles r
WHERE ai.role_id = r.id
  AND ai.role_code IS NULL;

ALTER TABLE access_invitations
    ALTER COLUMN role_code SET NOT NULL,
    ALTER COLUMN role_id DROP NOT NULL;

DO $$
DECLARE
    v_fk text;
BEGIN
    SELECT tc.constraint_name INTO v_fk
    FROM information_schema.table_constraints tc
    JOIN information_schema.key_column_usage kcu
      ON tc.constraint_name = kcu.constraint_name
     AND tc.table_schema = kcu.table_schema
    WHERE tc.table_schema = current_schema()
      AND tc.table_name = 'access_invitations'
      AND tc.constraint_type = 'FOREIGN KEY'
      AND kcu.column_name = 'role_id';

    IF v_fk IS NOT NULL THEN
        EXECUTE format('ALTER TABLE access_invitations DROP CONSTRAINT %I', v_fk);
    END IF;
END $$;

ALTER TABLE access_invitations
    ADD CONSTRAINT fk_access_invitations_role_id
        FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE SET NULL;

DO $$
DECLARE
    v_fk record;
BEGIN
    FOR v_fk IN
        SELECT tc.constraint_name, kcu.column_name
        FROM information_schema.table_constraints tc
        JOIN information_schema.key_column_usage kcu
          ON tc.constraint_name = kcu.constraint_name
         AND tc.table_schema = kcu.table_schema
        WHERE tc.table_schema = current_schema()
          AND tc.table_name = 'role_delegation_rules'
          AND tc.constraint_type = 'FOREIGN KEY'
          AND kcu.column_name IN ('delegator_role_id', 'delegated_role_id')
    LOOP
        EXECUTE format('ALTER TABLE role_delegation_rules DROP CONSTRAINT %I', v_fk.constraint_name);
    END LOOP;
END $$;

ALTER TABLE role_delegation_rules
    ADD CONSTRAINT fk_role_delegation_rules_delegator
        FOREIGN KEY (delegator_role_id) REFERENCES roles (id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_role_delegation_rules_delegated
        FOREIGN KEY (delegated_role_id) REFERENCES roles (id) ON DELETE CASCADE;
