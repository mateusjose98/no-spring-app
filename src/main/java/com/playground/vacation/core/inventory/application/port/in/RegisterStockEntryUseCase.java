package com.playground.vacation.core.inventory.application.port.in;

import java.util.UUID;

import com.playground.vacation.shared.application.result.UseCaseResult;

public interface RegisterStockEntryUseCase {

  UseCaseResult<RegisterStockEntryOutput> execute(
      RegisterStockEntryInput input);

  record RegisterStockEntryInput(
      UUID productId,
      UUID userId,
      long quantity,
      String reason) {
  }
}
