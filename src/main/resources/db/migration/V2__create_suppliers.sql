CREATE TABLE suppliers (
    id UUID PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    tax_id VARCHAR(14) NOT NULL,
    email VARCHAR(200) NOT NULL,
    active BOOLEAN NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT uk_suppliers_tax_id UNIQUE (tax_id),
    CONSTRAINT uk_suppliers_email UNIQUE (email)
);