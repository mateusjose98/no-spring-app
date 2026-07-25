package com.playground.vacation.core.inventory.application.service;

import java.util.List;
import java.util.Objects;

import com.playground.vacation.core.inventory.application.port.in.RegisterStockEntryOutput;
import com.playground.vacation.core.inventory.application.port.in.RegisterStockEntryUseCase;
import com.playground.vacation.core.inventory.application.port.out.InventoryUnitOfWork;
import com.playground.vacation.core.inventory.domain.model.InventoryBalance;
import com.playground.vacation.core.inventory.domain.model.InventoryMovement;
import com.playground.vacation.shared.application.result.UseCaseResult;
import com.playground.vacation.shared.domain.validation.ValidationError;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

public final class RegisterStockEntryService
    implements RegisterStockEntryUseCase {

  private final InventoryUnitOfWork unitOfWork;

  public RegisterStockEntryService(
      InventoryUnitOfWork unitOfWork) {

    this.unitOfWork = Objects.requireNonNull(
        unitOfWork,
        "Inventory unit of work is required");
  }

  @Override
  public UseCaseResult<RegisterStockEntryOutput> execute(
      RegisterStockEntryInput input) {

    if (input == null) {
      return UseCaseResult.validationFailure(
          List.of(
              ValidationError.global(
                  "REGISTER_STOCK_ENTRY_INPUT_REQUIRED",
                  "Register stock entry input is required")));
    }

    var notification = new ValidationNotification();

    var optionalMovement = InventoryMovement.createEntry(
        input.productId(),
        input.userId(),
        input.quantity(),
        input.reason(),
        notification);

    if (notification.hasErrors()) {
      return UseCaseResult.validationFailure(
          notification.errors());
    }

    var movement = optionalMovement.orElseThrow(
        () -> new IllegalStateException(
            "Inventory movement creation returned no movement without validation errors"));

    return unitOfWork.execute(transaction -> {
      if (!transaction.productExists(
          movement.productId())) {

        return UseCaseResult.notFound(
            ValidationError.field(
                "INVENTORY_PRODUCT_NOT_FOUND",
                "productId",
                "Inventory product was not found"));
      }

      if (!transaction.userExists(
          movement.userId())) {

        return UseCaseResult.notFound(
            ValidationError.field(
                "INVENTORY_USER_NOT_FOUND",
                "userId",
                "Inventory user was not found"));
      }

      var existingBalance = transaction.findBalanceForUpdate(
          movement.productId());

      var updatedBalance = existingBalance
          .orElseGet(() -> InventoryBalance.empty(
              movement.productId()))
          .add(movement.quantity());

      /*
       * As duas operações usam o mesmo Handle transacional.
       * Uma exception em qualquer uma provoca rollback.
       */
      transaction.saveMovement(movement);

      if (existingBalance.isPresent()) {
        transaction.updateBalance(updatedBalance);
      } else {
        transaction.insertBalance(updatedBalance);
      }

      return UseCaseResult.success(
          RegisterStockEntryOutput.from(
              movement,
              updatedBalance.quantity()));
    });
  }
}
