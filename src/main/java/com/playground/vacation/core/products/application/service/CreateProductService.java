package com.playground.vacation.core.products.application.service;

import java.util.List;
import java.util.Objects;

import com.playground.vacation.core.products.application.port.in.CreateProductOutput;
import com.playground.vacation.core.products.application.port.in.CreateProductUseCase;
import com.playground.vacation.core.products.application.port.out.ProductRepository;
import com.playground.vacation.core.products.domain.model.Product;
import com.playground.vacation.core.supplier.application.port.out.SupplierRepository;
import com.playground.vacation.shared.application.result.UseCaseResult;
import com.playground.vacation.shared.domain.validation.ValidationError;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

public final class CreateProductService
    implements CreateProductUseCase {

  private final ProductRepository productRepository;
  private final SupplierRepository supplierRepository;

  public CreateProductService(
      ProductRepository productRepository,
      SupplierRepository supplierRepository) {

    this.productRepository = Objects.requireNonNull(
        productRepository,
        "Product repository is required");

    this.supplierRepository = Objects.requireNonNull(
        supplierRepository,
        "Supplier repository is required");
  }

  @Override
  public UseCaseResult<CreateProductOutput> execute(
      CreateProductInput input) {

    if (input == null) {
      return UseCaseResult.validationFailure(
          List.of(
              ValidationError.global(
                  "CREATE_PRODUCT_INPUT_REQUIRED",
                  "Create product input is required")));
    }

    var notification = new ValidationNotification();

    var optionalProduct = Product.create(
        input.supplierId(),
        input.sku(),
        input.name(),
        input.description(),
        input.price(),
        notification);

    if (notification.hasErrors()) {
      return UseCaseResult.validationFailure(
          notification.errors());
    }

    var product = optionalProduct.orElseThrow(
        () -> new IllegalStateException(
            "Product creation returned no product without validation errors"));

    if (supplierRepository
        .findById(product.supplierId())
        .isEmpty()) {

      return UseCaseResult.notFound(
          ValidationError.field(
              "PRODUCT_SUPPLIER_NOT_FOUND",
              "supplierId",
              "Product supplier was not found"));
    }

    if (productRepository
        .findBySku(product.sku())
        .isPresent()) {

      return UseCaseResult.conflict(
          ValidationError.field(
              "PRODUCT_SKU_ALREADY_EXISTS",
              "sku",
              "A product with this sku already exists"));
    }

    productRepository.save(product);

    return UseCaseResult.success(
        CreateProductOutput.from(product));
  }
}