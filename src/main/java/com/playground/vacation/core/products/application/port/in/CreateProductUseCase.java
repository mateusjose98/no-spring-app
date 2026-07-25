package com.playground.vacation.core.products.application.port.in;

import java.math.BigDecimal;
import java.util.UUID;

import com.playground.vacation.shared.application.result.UseCaseResult;
import com.playground.vacation.shared.application.security.Actor;

public interface CreateProductUseCase {

  UseCaseResult<CreateProductOutput> execute(
      CreateProductInput input);

  record CreateProductInput(
      UUID supplierId,
      String sku,
      String name,
      String description,
      BigDecimal price,
      Actor actor) {
    public CreateProductInput(UUID supplierId, String sku, String name, String description, BigDecimal price) {
      this(supplierId, sku, name, description, price,
          com.playground.vacation.shared.application.security.SystemActor.BOOTSTRAP);
    }
  }
}
