package com.playground.vacation.core.inventory.adapter.out;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.jdbi.v3.core.Handle;
import org.jdbi.v3.core.mapper.RowMapper;
import org.jdbi.v3.core.statement.StatementContext;

import com.playground.vacation.core.inventory.application.port.out.InventoryTransaction;
import com.playground.vacation.core.inventory.domain.model.InventoryBalance;
import com.playground.vacation.core.inventory.domain.model.InventoryMovement;

final class JdbiInventoryTransaction
    implements InventoryTransaction {

  private final Handle handle;

  JdbiInventoryTransaction(Handle handle) {
    this.handle = Objects.requireNonNull(
        handle,
        "Jdbi handle is required");
  }

  @Override
  public boolean productExists(UUID productId) {
    return handle.createQuery("""
        SELECT EXISTS (
            SELECT 1
            FROM products
            WHERE id = :productId
        )
        """)
        .bind("productId", productId)
        .mapTo(boolean.class)
        .one();
  }

  @Override
  public boolean userExists(UUID userId) {
    return handle.createQuery("""
        SELECT EXISTS (
            SELECT 1
            FROM users
            WHERE id = :userId
        )
        """)
        .bind("userId", userId)
        .mapTo(boolean.class)
        .one();
  }

  @Override
  public Optional<InventoryBalance> findBalanceForUpdate(
      UUID productId) {

    return handle.createQuery("""
        SELECT
            product_id,
            quantity,
            updated_at
        FROM inventory_balances
        WHERE product_id = :productId
        FOR UPDATE
        """)
        .bind("productId", productId)
        .map(new InventoryBalanceRowMapper())
        .findOne();
  }

  @Override
  public void insertBalance(
      InventoryBalance balance) {

    handle.createUpdate("""
        INSERT INTO inventory_balances (
            product_id,
            quantity,
            updated_at
        )
        VALUES (
            :productId,
            :quantity,
            :updatedAt
        )
        """)
        .bind("productId", balance.productId())
        .bind("quantity", balance.quantity())
        .bind("updatedAt", balance.updatedAt())
        .execute();
  }

  @Override
  public void updateBalance(
      InventoryBalance balance) {

    var updatedRows = handle.createUpdate("""
        UPDATE inventory_balances
        SET
            quantity = :quantity,
            updated_at = :updatedAt
        WHERE product_id = :productId
        """)
        .bind("productId", balance.productId())
        .bind("quantity", balance.quantity())
        .bind("updatedAt", balance.updatedAt())
        .execute();

    if (updatedRows != 1) {
      throw new IllegalStateException(
          "Inventory balance update affected an unexpected number of rows");
    }
  }

  @Override
  public void saveMovement(
      InventoryMovement movement) {

    handle.createUpdate("""
        INSERT INTO inventory_movements (
            id,
            product_id,
            user_id,
            actor_id,
            movement_type,
            quantity,
            reason,
            created_at
        )
        VALUES (
            :id,
            :productId,
            :userId,
            :actorId,
            :movementType,
            :quantity,
            :reason,
            :createdAt
        )
        """)
        .bind("id", movement.id())
        .bind("productId", movement.productId())
        .bind("userId", movement.userId())
        .bind("actorId", movement.actorId())
        .bind("movementType", movement.type().name())
        .bind("quantity", movement.quantity())
        .bind("reason", movement.reason())
        .bind("createdAt", movement.createdAt())
        .execute();
  }

  private static final class InventoryBalanceRowMapper
      implements RowMapper<InventoryBalance> {

    @Override
    public InventoryBalance map(
        ResultSet resultSet,
        StatementContext context)
        throws SQLException {

      return InventoryBalance.restore(
          resultSet.getObject(
              "product_id",
              UUID.class),
          resultSet.getLong("quantity"),
          resultSet.getObject(
              "updated_at",
              OffsetDateTime.class)
              .toInstant());
    }
  }
}
