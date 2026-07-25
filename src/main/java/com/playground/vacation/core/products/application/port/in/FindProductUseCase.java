package com.playground.vacation.core.products.application.port.in;

import java.util.List;
import java.util.UUID;
import com.playground.vacation.shared.application.result.UseCaseResult;

public interface FindProductUseCase {
  UseCaseResult<CreateProductOutput> byId(UUID id);

  UseCaseResult<List<CreateProductOutput>> byName(String name);
}
