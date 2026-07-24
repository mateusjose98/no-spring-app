CREATE TABLE products (
    id UUID PRIMARY KEY,
    supplier_id UUID NOT NULL,
    sku VARCHAR(50) NOT NULL,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(500) NOT NULL,
    price DECIMAL(15, 2) NOT NULL,
    active BOOLEAN NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT uk_products_sku UNIQUE (sku),

    CONSTRAINT fk_products_supplier
        FOREIGN KEY (supplier_id)
        REFERENCES suppliers (id),

    CONSTRAINT ck_products_price_positive
        CHECK (price > 0)
);