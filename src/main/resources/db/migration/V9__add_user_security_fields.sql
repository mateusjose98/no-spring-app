-- Additional security fields on users
ALTER TABLE users ADD COLUMN account_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
    CONSTRAINT ck_users_account_status CHECK (account_status IN ('ACTIVE', 'LOCKED', 'DISABLED'));

ALTER TABLE users ADD COLUMN last_password_changed_at TIMESTAMP WITH TIME ZONE;

ALTER TABLE users ADD COLUMN session_version INT NOT NULL DEFAULT 0;

-- Additional fields on user_sessions (already created in V8)
ALTER TABLE user_sessions ADD COLUMN revocation_reason VARCHAR(255);

ALTER TABLE user_sessions ADD COLUMN device_info VARCHAR(500);

ALTER TABLE user_sessions ADD COLUMN ip_address VARCHAR(45);
