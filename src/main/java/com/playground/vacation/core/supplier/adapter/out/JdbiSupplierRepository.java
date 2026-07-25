package com.playground.vacation.core.supplier.adapter.out;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.jdbi.v3.core.Jdbi;
import org.jdbi.v3.core.mapper.RowMapper;
import org.jdbi.v3.core.statement.StatementContext;

import com.playground.vacation.core.supplier.application.port.out.SupplierRepository;
import com.playground.vacation.core.supplier.domain.model.Supplier;

public final class JdbiSupplierRepository
        implements SupplierRepository {

    private final Jdbi jdbi;

    public JdbiSupplierRepository(Jdbi jdbi) {
        this.jdbi = Objects.requireNonNull(
                jdbi,
                "Jdbi is required");
    }

    @Override
    public void save(Supplier supplier) {
        Objects.requireNonNull(
                supplier,
                "Supplier is required");

        jdbi.useHandle(handle -> handle.createUpdate("""
                INSERT INTO suppliers (
                    id,
                    name,
                    tax_id,
                    email,
                    active,
                    created_at
                )
                VALUES (
                    :id,
                    :name,
                    :taxId,
                    :email,
                    :active,
                    :createdAt
                )
                """)
                .bind("id", supplier.id())
                .bind("name", supplier.name())
                .bind("taxId", supplier.taxId())
                .bind("email", supplier.email())
                .bind("active", supplier.active())
                .bind("createdAt", supplier.createdAt())
                .execute());
    }

    @Override
    public Optional<Supplier> findById(UUID id) {
        return jdbi.withHandle(handle -> handle.createQuery("""
                SELECT
                    id,
                    name,
                    tax_id,
                    email,
                    active,
                    created_at
                FROM suppliers
                WHERE id = :id
                """)
                .bind("id", id)
                .map(new SupplierRowMapper())
                .findOne());
    }

    @Override
    public Optional<Supplier> findByTaxId(String taxId) {
        return jdbi.withHandle(handle -> handle.createQuery("""
                SELECT
                    id,
                    name,
                    tax_id,
                    email,
                    active,
                    created_at
                FROM suppliers
                WHERE tax_id = :taxId
                """)
                .bind("taxId", taxId)
                .map(new SupplierRowMapper())
                .findOne());
    }

    @Override
    public Optional<Supplier> findByEmail(String email) {
        return jdbi.withHandle(handle -> handle.createQuery("""
                SELECT
                    id,
                    name,
                    tax_id,
                    email,
                    active,
                    created_at
                FROM suppliers
                WHERE email = :email
                """)
                .bind("email", email)
                .map(new SupplierRowMapper())
                .findOne());
    }

    @Override
    public void update(Supplier supplier) {
        jdbi.useHandle(handle -> handle.createUpdate("""
                UPDATE suppliers SET active = :active WHERE id = :id
                """).bind("id", supplier.id()).bind("active", supplier.active()).execute());
    }

    private static final class SupplierRowMapper
            implements RowMapper<Supplier> {

        @Override
        public Supplier map(
                ResultSet resultSet,
                StatementContext context)
                throws SQLException {

            return Supplier.restore(
                    resultSet.getObject("id", UUID.class),
                    resultSet.getString("name"),
                    resultSet.getString("tax_id"),
                    resultSet.getString("email"),
                    resultSet.getBoolean("active"),
                    resultSet.getObject(
                            "created_at",
                            OffsetDateTime.class)
                            .toInstant());
        }
    }
}
