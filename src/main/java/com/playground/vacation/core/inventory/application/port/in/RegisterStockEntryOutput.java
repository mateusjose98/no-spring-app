package com.playground.vacation.core.inventory.application.port.in;

import java.time.Instant;
import java.util.UUID;

import com.playground.vacation.core.inventory.domain.model.InventoryMovement;

public record RegisterStockEntryOutput(
    UUID movementId,
    UUID productId,
    UUID userId,
    long quantityAdded,
    long currentQuantity,
    Instant createdAt) {

  public static RegisterStockEntryOutput from(
      InventoryMovement movement,
      long currentQuantity) {

    return new RegisterStockEntryOutput(
        movement.id(),
        movement.productId(),
        movement.userId(),
        movement.quantity(),
        currentQuantity,
        movement.createdAt());
  }
}
