package com.playground.vacation.core.inventory.application.port.in;

import java.time.Instant;
import java.util.UUID;
import com.playground.vacation.core.inventory.domain.model.InventoryMovement;

public record RegisterStockExitOutput(UUID movementId, UUID productId, UUID userId,
    long quantityRemoved, long currentQuantity, Instant createdAt) {
  public static RegisterStockExitOutput from(InventoryMovement movement, long currentQuantity) {
    return new RegisterStockExitOutput(movement.id(), movement.productId(), movement.userId(),
        movement.quantity(), currentQuantity, movement.createdAt());
  }
}
