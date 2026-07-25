package com.playground.vacation.core.inventory.application.port.in;

import java.util.UUID;
import com.playground.vacation.shared.application.result.UseCaseResult;

public interface RegisterStockExitUseCase {
  UseCaseResult<RegisterStockExitOutput> execute(RegisterStockExitInput input);
  record RegisterStockExitInput(UUID productId, UUID userId, long quantity, String reason) { }
}
