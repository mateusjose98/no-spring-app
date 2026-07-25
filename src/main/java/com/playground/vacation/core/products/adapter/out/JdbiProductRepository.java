package com.playground.vacation.core.products.adapter.out;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.jdbi.v3.core.Jdbi;
import org.jdbi.v3.core.mapper.RowMapper;
import org.jdbi.v3.core.statement.StatementContext;

import com.playground.vacation.core.products.application.port.out.ProductRepository;
import com.playground.vacation.core.products.domain.model.Product;

public final class JdbiProductRepository
        implements ProductRepository {

    private final Jdbi jdbi;

    public JdbiProductRepository(Jdbi jdbi) {
        this.jdbi = Objects.requireNonNull(
                jdbi,
                "Jdbi is required");
    }

    @Override
    public void save(Product product) {
        Objects.requireNonNull(
                product,
                "Product is required");

        jdbi.useHandle(handle -> handle.createUpdate("""
                INSERT INTO products (
                    id,
                    supplier_id,
                    sku,
                    name,
                    description,
                    price,
                    active,
                    created_at
                )
                VALUES (
                    :id,
                    :supplierId,
                    :sku,
                    :name,
                    :description,
                    :price,
                    :active,
                    :createdAt
                )
                """)
                .bind("id", product.id())
                .bind("supplierId", product.supplierId())
                .bind("sku", product.sku())
                .bind("name", product.name())
                .bind("description", product.description())
                .bind("price", product.price())
                .bind("active", product.active())
                .bind("createdAt", product.createdAt())
                .execute());
    }

    @Override
    public Optional<Product> findById(UUID id) {
        return jdbi.withHandle(handle -> handle.createQuery("""
                SELECT
                    id,
                    supplier_id,
                    sku,
                    name,
                    description,
                    price,
                    active,
                    created_at
                FROM products
                WHERE id = :id
                """)
                .bind("id", id)
                .map(new ProductRowMapper())
                .findOne());
    }

    @Override
    public Optional<Product> findBySku(String sku) {
        return jdbi.withHandle(handle -> handle.createQuery("""
                SELECT
                    id,
                    supplier_id,
                    sku,
                    name,
                    description,
                    price,
                    active,
                    created_at
                FROM products
                WHERE sku = :sku
                """)
                .bind("sku", sku)
                .map(new ProductRowMapper())
                .findOne());
    }

    @Override
    public java.util.List<Product> findByNameContaining(String name) {
        return jdbi.withHandle(handle -> handle.createQuery("""
                SELECT id, supplier_id, sku, name, description, price, active, created_at
                FROM products WHERE LOWER(name) LIKE :name ORDER BY name
                """).bind("name", "%" + name.toLowerCase(java.util.Locale.ROOT) + "%")
                .map(new ProductRowMapper()).list());
    }

    private static final class ProductRowMapper
            implements RowMapper<Product> {

        @Override
        public Product map(
                ResultSet resultSet,
                StatementContext context)
                throws SQLException {

            return Product.restore(
                    resultSet.getObject("id", UUID.class),
                    resultSet.getObject("supplier_id", UUID.class),
                    resultSet.getString("sku"),
                    resultSet.getString("name"),
                    resultSet.getString("description"),
                    resultSet.getBigDecimal("price"),
                    resultSet.getBoolean("active"),
                    resultSet.getObject(
                            "created_at",
                            OffsetDateTime.class)
                            .toInstant());
        }
    }
}
