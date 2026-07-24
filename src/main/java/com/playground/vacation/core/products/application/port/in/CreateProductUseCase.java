package com.playground.vacation.core.products.application.port.in;

import java.math.BigDecimal;
import java.util.UUID;

import com.playground.vacation.shared.application.result.UseCaseResult;

public interface CreateProductUseCase {

  UseCaseResult<CreateProductOutput> execute(
      CreateProductInput input);

  record CreateProductInput(
      UUID supplierId,
      String sku,
      String name,
      String description,
      BigDecimal price) {
  }
}