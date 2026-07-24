package com.playground.vacation.core.supplier.application.port.in;

import java.time.Instant;
import java.util.UUID;

import com.playground.vacation.core.supplier.domain.model.Supplier;

public record CreateSupplierOutput(
    UUID id,
    String name,
    String taxId,
    String email,
    boolean active,
    Instant createdAt) {

  public static CreateSupplierOutput from(
      Supplier supplier) {

    return new CreateSupplierOutput(
        supplier.id(),
        supplier.name(),
        supplier.taxId(),
        supplier.email(),
        supplier.active(),
        supplier.createdAt());
  }
}