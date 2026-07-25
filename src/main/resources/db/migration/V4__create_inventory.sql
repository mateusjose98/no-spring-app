

CREATE TABLE inventory_balances (
    product_id UUID PRIMARY KEY,
    quantity BIGINT NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT fk_inventory_balances_product
        FOREIGN KEY (product_id)
        REFERENCES products (id),

    CONSTRAINT ck_inventory_balances_quantity
        CHECK (quantity >= 0)
);

CREATE TABLE inventory_movements (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL,
    movement_type VARCHAR(20) NOT NULL,
    quantity BIGINT NOT NULL,
    reason VARCHAR(250) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT fk_inventory_movements_product
        FOREIGN KEY (product_id)
        REFERENCES products (id),

    CONSTRAINT ck_inventory_movements_quantity
        CHECK (quantity > 0),

    CONSTRAINT ck_inventory_movements_type
        CHECK (movement_type IN ('ENTRY'))
);

CREATE INDEX idx_inventory_movements_product
    ON inventory_movements (product_id);