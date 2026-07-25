package com.playground.vacation.core.supplier.application.service;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import com.playground.vacation.core.supplier.application.port.in.*;
import com.playground.vacation.core.supplier.application.port.out.SupplierRepository;
import com.playground.vacation.core.supplier.domain.model.Supplier;
import com.playground.vacation.shared.application.result.UseCaseResult;
import com.playground.vacation.shared.domain.validation.ValidationError;

public final class GetSupplierService implements GetSupplierUseCase {
  private final SupplierRepository repository;

  public GetSupplierService(SupplierRepository repository) {
    this.repository = Objects.requireNonNull(repository, "Supplier repository is required");
  }

  public UseCaseResult<CreateSupplierOutput> byId(UUID id) {
    if (id == null)
      return UseCaseResult
          .validationFailure(List.of(ValidationError.field("SUPPLIER_ID_REQUIRED", "id", "Supplier id is required")));
    return repository.findById(id).map(s -> UseCaseResult.success(CreateSupplierOutput.from(s)))
        .orElseGet(() -> notFound("id"));
  }

  public UseCaseResult<CreateSupplierOutput> byTaxId(String taxId) {
    var normalized = Supplier.normalizeTaxIdForLookup(taxId);
    if (normalized.isBlank())
      return UseCaseResult.validationFailure(
          List.of(ValidationError.field("SUPPLIER_TAX_ID_REQUIRED", "taxId", "Supplier tax id is required")));
    return repository.findByTaxId(normalized).map(s -> UseCaseResult.success(CreateSupplierOutput.from(s)))
        .orElseGet(() -> notFound("taxId"));
  }

  private UseCaseResult<CreateSupplierOutput> notFound(String field) {
    return UseCaseResult.notFound(ValidationError.field("SUPPLIER_NOT_FOUND", field, "Supplier was not found"));
  }
}
