package com.playground.vacation.core.supplier.application.service;

import java.util.List;
import java.util.Objects;

import com.playground.vacation.core.supplier.application.port.in.CreateSupplierOutput;
import com.playground.vacation.core.supplier.application.port.in.CreateSupplierUseCase;
import com.playground.vacation.core.supplier.application.port.out.SupplierRepository;
import com.playground.vacation.core.supplier.domain.model.Supplier;
import com.playground.vacation.shared.application.result.UseCaseResult;
import com.playground.vacation.shared.application.security.AuthenticatedActor;
import com.playground.vacation.shared.domain.validation.ValidationError;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

public final class CreateSupplierService
    implements CreateSupplierUseCase {

  private final SupplierRepository supplierRepository;

  public CreateSupplierService(
      SupplierRepository supplierRepository) {

    this.supplierRepository = Objects.requireNonNull(
        supplierRepository,
        "Supplier repository is required");
  }

  @Override
  public UseCaseResult<CreateSupplierOutput> execute(
      CreateSupplierInput input) {

    if (input == null) {
      return UseCaseResult.validationFailure(
          List.of(
              ValidationError.global(
                  "CREATE_SUPPLIER_INPUT_REQUIRED",
                  "Create supplier input is required")));
    }
    if (input.actor() == null) {
      return UseCaseResult.unauthorized(ValidationError.global(
          "ACTOR_REQUIRED", "Authenticated actor is required"));
    }
    if (input.actor() instanceof AuthenticatedActor actor && !actor.hasPermission("INVENTORY_WRITE")) {
      return UseCaseResult.forbidden(ValidationError.global(
          "INVENTORY_WRITE_PERMISSION_REQUIRED", "Caller does not have INVENTORY_WRITE permission"));
    }

    var notification = new ValidationNotification();

    var optionalSupplier = Supplier.create(
        input.name(),
        input.taxId(),
        input.email(),
        notification);

    if (notification.hasErrors()) {
      return UseCaseResult.validationFailure(
          notification.errors());
    }

    var supplier = optionalSupplier.orElseThrow(
        () -> new IllegalStateException(
            "Supplier creation returned no supplier without validation errors"));

    if (supplierRepository
        .findByTaxId(supplier.taxId())
        .isPresent()) {

      return UseCaseResult.conflict(
          ValidationError.field(
              "SUPPLIER_TAX_ID_ALREADY_EXISTS",
              "taxId",
              "A supplier with this tax id already exists"));
    }

    if (supplierRepository
        .findByEmail(supplier.email())
        .isPresent()) {

      return UseCaseResult.conflict(
          ValidationError.field(
              "SUPPLIER_EMAIL_ALREADY_EXISTS",
              "email",
              "A supplier with this email already exists"));
    }

    supplierRepository.save(supplier);

    return UseCaseResult.success(
        CreateSupplierOutput.from(supplier));
  }
}
