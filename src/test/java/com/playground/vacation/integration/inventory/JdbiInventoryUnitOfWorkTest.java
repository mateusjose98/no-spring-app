package com.playground.vacation.integration.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.playground.vacation.bootstrap.ApplicationProperties;
import com.playground.vacation.bootstrap.DatabaseFactory;
import com.playground.vacation.bootstrap.DatabaseFactory.DatabaseComponents;
import com.playground.vacation.core.inventory.adapter.out.JdbiInventoryUnitOfWork;
import com.playground.vacation.core.inventory.domain.model.InventoryBalance;
import com.playground.vacation.core.inventory.domain.model.InventoryMovement;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

class JdbiInventoryUnitOfWorkTest {

  private DatabaseComponents database;
  private JdbiInventoryUnitOfWork unitOfWork;

  @BeforeEach
  void setUp() {
    var properties = ApplicationProperties.load();

    database = DatabaseFactory.create(properties);

    unitOfWork = new JdbiInventoryUnitOfWork(
        database.jdbi());
  }

  @AfterEach
  void tearDown() {
    if (database != null) {
      database.close();
    }
  }

  @Test
  void shouldRollbackMovementWhenBalancePersistenceFails() {
    var supplierId = UUID.randomUUID();
    var productId = UUID.randomUUID();
    var userId = UUID.randomUUID();

    insertSupplier(supplierId);
    insertProduct(productId, supplierId);
    insertUser(userId);

    var notification = new ValidationNotification();

    var movement = InventoryMovement.createEntry(
        productId,
        userId,
        10,
        "Initial stock",
        notification)
        .orElseThrow();

    /*
     * InventoryBalance.restore permite montar um estado inválido
     * para simular uma falha de infraestrutura.
     *
     * O banco rejeitará quantity = -1 por causa da constraint:
     *
     * CHECK (quantity >= 0)
     */
    var invalidBalance = InventoryBalance.restore(
        productId,
        -1,
        Instant.now().truncatedTo(ChronoUnit.MICROS));

    assertThrows(
        RuntimeException.class,
        () -> unitOfWork.execute(transaction -> {
          transaction.saveMovement(movement);

          /*
           * Esta operação falha depois de o movimento ter sido
           * inserido dentro da mesma transação.
           */
          transaction.insertBalance(invalidBalance);

          return null;
        }));

    assertEquals(
        0,
        countMovements(productId));

    assertEquals(
        0,
        countBalances(productId));
  }

  private void insertSupplier(UUID supplierId) {
    database.jdbi().useHandle(handle -> handle.createUpdate("""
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
        .bind("id", supplierId)
        .bind("name", "Rollback Supplier")
        .bind(
            "taxId",
            randomTaxId())
        .bind(
            "email",
            "rollback-supplier-%s@example.com"
                .formatted(UUID.randomUUID()))
        .bind("active", true)
        .bind(
            "createdAt",
            Instant.now()
                .truncatedTo(ChronoUnit.MICROS))
        .execute());
  }

  private void insertProduct(
      UUID productId,
      UUID supplierId) {

    database.jdbi().useHandle(handle -> handle.createUpdate("""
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
        .bind("id", productId)
        .bind("supplierId", supplierId)
        .bind(
            "sku",
            "ROLLBACK-%s".formatted(
                UUID.randomUUID()
                    .toString()
                    .substring(0, 8)
                    .toUpperCase()))
        .bind("name", "Rollback Product")
        .bind(
            "description",
            "Product used to validate transaction rollback")
        .bind(
            "price",
            new BigDecimal("100.00"))
        .bind("active", true)
        .bind(
            "createdAt",
            Instant.now()
                .truncatedTo(ChronoUnit.MICROS))
        .execute());
  }

  private void insertUser(UUID userId) {
    database.jdbi().useHandle(handle -> handle.createUpdate("""
        INSERT INTO users (
            id,
            name,
            email,
            active,
            created_at
        )
        VALUES (
            :id,
            :name,
            :email,
            :active,
            :createdAt
        )
        """)
        .bind("id", userId)
        .bind("name", "Rollback User")
        .bind(
            "email",
            "rollback-user-%s@example.com"
                .formatted(UUID.randomUUID()))
        .bind("active", true)
        .bind(
            "createdAt",
            Instant.now()
                .truncatedTo(ChronoUnit.MICROS))
        .execute());
  }

  private long countMovements(UUID productId) {
    return database.jdbi().withHandle(handle -> handle.createQuery("""
        SELECT COUNT(*)
        FROM inventory_movements
        WHERE product_id = :productId
        """)
        .bind("productId", productId)
        .mapTo(long.class)
        .one());
  }

  private long countBalances(UUID productId) {
    return database.jdbi().withHandle(handle -> handle.createQuery("""
        SELECT COUNT(*)
        FROM inventory_balances
        WHERE product_id = :productId
        """)
        .bind("productId", productId)
        .mapTo(long.class)
        .one());
  }

  private String randomTaxId() {
    var digits = UUID.randomUUID()
        .toString()
        .replaceAll("\\D", "");

    return (digits + "00000000000000")
        .substring(0, 14);
  }
}
