CREATE TABLE roles (
    code VARCHAR(32) PRIMARY KEY,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_roles_code CHECK (length(trim(code)) > 0 AND code = upper(trim(code)))
);
INSERT INTO roles(code) VALUES ('USER'), ('ADMIN');

CREATE TABLE user_roles (
    user_id UUID NOT NULL REFERENCES users(id),
    role_code VARCHAR(32) NOT NULL REFERENCES roles(code),
    assigned_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    assigned_by UUID REFERENCES users(id),
    PRIMARY KEY (user_id, role_code)
);
CREATE INDEX ix_user_roles_role ON user_roles(role_code, user_id);

-- Backfill all existing customers. New registrations assign USER in their transaction.
INSERT INTO user_roles(user_id, role_code, assigned_at)
SELECT id, 'USER', CURRENT_TIMESTAMP FROM users;

CREATE TABLE role_audit (
    id UUID PRIMARY KEY,
    actor_user_id UUID REFERENCES users(id),
    target_user_id UUID NOT NULL REFERENCES users(id),
    role_code VARCHAR(32) NOT NULL REFERENCES roles(code),
    action VARCHAR(32) NOT NULL,
    occurred_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    request_id VARCHAR(128) NOT NULL,
    CONSTRAINT ck_role_audit_action CHECK (action IN ('ROLE_ASSIGNED', 'ROLE_REVOKED', 'ADMIN_BOOTSTRAPPED')),
    CONSTRAINT ck_role_audit_actor CHECK (actor_user_id IS NOT NULL OR action = 'ADMIN_BOOTSTRAPPED')
);
CREATE INDEX ix_role_audit_target_time ON role_audit(target_user_id, occurred_at);
