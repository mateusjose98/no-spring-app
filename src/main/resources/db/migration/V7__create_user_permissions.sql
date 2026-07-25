CREATE TABLE user_permissions (
    user_id UUID NOT NULL,
    permission VARCHAR(50) NOT NULL,

    CONSTRAINT pk_user_permissions PRIMARY KEY (user_id, permission),
    CONSTRAINT fk_user_permissions_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_user_permissions_permission CHECK (
        permission IN (
            'USER_READ',
            'USER_WRITE',
            'USER_SELF_WRITE',
            'USER_DELETE',
            'USER_SELF_DELETE',
            'INVENTORY_READ',
            'INVENTORY_WRITE'
        )
    )
);

CREATE INDEX idx_user_permissions_user_id
    ON user_permissions (user_id);
