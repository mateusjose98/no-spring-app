package com.playground.vacation.core.products.adapter.in.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateProductRequest(
    UUID supplierId,
    String sku,
    String name,
    String description,
    BigDecimal price) {
}