package com.playground.vacation.core.products.application.port.in;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.playground.vacation.core.products.domain.model.Product;

public record CreateProductOutput(
    UUID id,
    UUID supplierId,
    String sku,
    String name,
    String description,
    BigDecimal price,
    boolean active,
    Instant createdAt) {

  public static CreateProductOutput from(Product product) {
    return new CreateProductOutput(
        product.id(),
        product.supplierId(),
        product.sku(),
        product.name(),
        product.description(),
        product.price(),
        product.active(),
        product.createdAt());
  }
}