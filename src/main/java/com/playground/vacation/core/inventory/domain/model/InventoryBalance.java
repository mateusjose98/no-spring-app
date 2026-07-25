package com.playground.vacation.core.inventory.domain.model;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

public final class InventoryBalance {

  private final UUID productId;
  private final long quantity;
  private final Instant updatedAt;

  private InventoryBalance(
      UUID productId,
      long quantity,
      Instant updatedAt) {

    this.productId = Objects.requireNonNull(productId);
    this.quantity = quantity;
    this.updatedAt = Objects.requireNonNull(updatedAt);
  }

  public static InventoryBalance empty(UUID productId) {
    return new InventoryBalance(
        productId,
        0,
        now());
  }

  public static InventoryBalance restore(
      UUID productId,
      long quantity,
      Instant updatedAt) {

    return new InventoryBalance(
        productId,
        quantity,
        updatedAt);
  }

  public InventoryBalance add(long amount) {
    if (amount <= 0) {
      throw new IllegalArgumentException(
          "Inventory amount must be greater than zero");
    }

    return new InventoryBalance(
        productId,
        Math.addExact(quantity, amount),
        now());
  }

  public InventoryBalance subtract(long amount) {
    if (amount <= 0) {
      throw new IllegalArgumentException(
          "Inventory amount must be greater than zero");
    }

    if (quantity < amount) {
      throw new IllegalArgumentException(
          "Inventory balance cannot be negative");
    }

    return new InventoryBalance(
        productId,
        quantity - amount,
        now());
  }

  private static Instant now() {
    return Instant.now()
        .truncatedTo(ChronoUnit.MICROS);
  }

  public UUID productId() {
    return productId;
  }

  public long quantity() {
    return quantity;
  }

  public Instant updatedAt() {
    return updatedAt;
  }
}
