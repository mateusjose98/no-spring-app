package com.playground.vacation.core.products.application.service;

import java.util.*;
import com.playground.vacation.core.products.application.port.in.*;
import com.playground.vacation.core.products.application.port.out.ProductRepository;
import com.playground.vacation.shared.application.result.UseCaseResult;
import com.playground.vacation.shared.domain.validation.ValidationError;

public final class FindProductService implements FindProductUseCase {
  private final ProductRepository repository;

  public FindProductService(ProductRepository repository) {
    this.repository = Objects.requireNonNull(repository, "Product repository is required");
  }

  public UseCaseResult<CreateProductOutput> byId(UUID id) {
    if (id == null)
      return UseCaseResult
          .validationFailure(List.of(ValidationError.field("PRODUCT_ID_REQUIRED", "id", "Product id is required")));
    return repository.findById(id).map(p -> UseCaseResult.success(CreateProductOutput.from(p))).orElseGet(
        () -> UseCaseResult.notFound(ValidationError.field("PRODUCT_NOT_FOUND", "id", "Product was not found")));
  }

  public UseCaseResult<List<CreateProductOutput>> byName(String name) {
    var query = name == null ? "" : name.trim().replaceAll("\\s+", " ");
    if (query.isBlank())
      return UseCaseResult.validationFailure(
          List.of(ValidationError.field("PRODUCT_NAME_QUERY_REQUIRED", "name", "Product name query is required")));
    return UseCaseResult
        .success(repository.findByNameContaining(query).stream().map(CreateProductOutput::from).toList());
  }
}
