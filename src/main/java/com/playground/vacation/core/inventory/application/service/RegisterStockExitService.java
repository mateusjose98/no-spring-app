package com.playground.vacation.core.inventory.application.service;

import java.util.List;
import java.util.Objects;
import com.playground.vacation.core.inventory.application.port.in.RegisterStockExitOutput;
import com.playground.vacation.core.inventory.application.port.in.RegisterStockExitUseCase;
import com.playground.vacation.core.inventory.application.port.out.InventoryUnitOfWork;
import com.playground.vacation.core.inventory.domain.model.InventoryMovement;
import com.playground.vacation.shared.application.result.UseCaseResult;
import com.playground.vacation.shared.domain.validation.ValidationError;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

public final class RegisterStockExitService implements RegisterStockExitUseCase {
  private final InventoryUnitOfWork unitOfWork;

  public RegisterStockExitService(InventoryUnitOfWork unitOfWork) {
    this.unitOfWork = Objects.requireNonNull(unitOfWork, "Inventory unit of work is required");
  }

  @Override
  public UseCaseResult<RegisterStockExitOutput> execute(RegisterStockExitInput input) {
    if (input == null)
      return UseCaseResult.validationFailure(List.of(ValidationError.global(
          "REGISTER_STOCK_EXIT_INPUT_REQUIRED", "Register stock exit input is required")));
    if (input.actor() == null)
      return UseCaseResult.unauthorized(ValidationError.global("ACTOR_REQUIRED", "Action actor is required"));
    var notification = new ValidationNotification();
    var optionalMovement = InventoryMovement.createExit(input.productId(), input.actor() instanceof com.playground.vacation.shared.application.security.AuthenticatedActor userActor ? userActor.userId() : null, input.actor().auditId(), input.quantity(),
        input.reason(), notification);

    if (notification.hasErrors())
      return UseCaseResult.validationFailure(notification.errors());
    if (input.actor() == null)
      return UseCaseResult.unauthorized(ValidationError.global(
          "ACTOR_REQUIRED", "Authenticated actor is required"));
    if (!input.actor().hasPermission("INVENTORY_WRITE"))
      return UseCaseResult.forbidden(ValidationError.global(
          "INVENTORY_WRITE_PERMISSION_REQUIRED", "Caller does not have INVENTORY_WRITE permission"));
    var movement = optionalMovement.orElseThrow();
    return unitOfWork.execute(transaction -> {
      if (!transaction.productExists(movement.productId()))
        return UseCaseResult.notFound(
            ValidationError.field("INVENTORY_PRODUCT_NOT_FOUND", "productId", "Inventory product was not found"));
      if (movement.userId() != null && !transaction.userExists(movement.userId()))
        return UseCaseResult
            .notFound(ValidationError.field("INVENTORY_USER_NOT_FOUND", "userId", "Inventory user was not found"));
      var balance = transaction.findBalanceForUpdate(movement.productId());
      if (balance.isEmpty() || balance.get().quantity() < movement.quantity())
        return UseCaseResult.validationFailure(List.of(ValidationError.field("INVENTORY_INSUFFICIENT_STOCK", "quantity",
            "Inventory quantity exceeds the available stock")));
      var updatedBalance = balance.get().subtract(movement.quantity());
      transaction.saveMovement(movement);
      transaction.updateBalance(updatedBalance);
      return UseCaseResult.success(RegisterStockExitOutput.from(movement, updatedBalance.quantity()));
    });
  }
}
