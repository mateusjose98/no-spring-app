ALTER TABLE inventory_movements
    ADD COLUMN user_id UUID;

ALTER TABLE inventory_movements
    ADD CONSTRAINT fk_inventory_movements_user
        FOREIGN KEY (user_id)
        REFERENCES users (id);

CREATE INDEX idx_inventory_movements_user
    ON inventory_movements (user_id);
