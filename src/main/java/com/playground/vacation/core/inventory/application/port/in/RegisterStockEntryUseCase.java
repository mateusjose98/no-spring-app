package com.playground.vacation.core.inventory.application.port.in;

import java.util.UUID;
import java.util.Set;

import com.playground.vacation.shared.application.result.UseCaseResult;
import com.playground.vacation.shared.application.security.Actor;

public interface RegisterStockEntryUseCase {

  UseCaseResult<RegisterStockEntryOutput> execute(
      RegisterStockEntryInput input);

  record RegisterStockEntryInput(
      UUID productId,
      long quantity,
      String reason,
      Actor actor) {
    public RegisterStockEntryInput(UUID productId, UUID userId, long quantity, String reason) {
      this(productId, quantity, reason, userId == null ? null
          : new com.playground.vacation.shared.application.security.AuthenticatedActor(userId, UUID.randomUUID(), Set.of("INVENTORY_WRITE")));
    }
  }
}
