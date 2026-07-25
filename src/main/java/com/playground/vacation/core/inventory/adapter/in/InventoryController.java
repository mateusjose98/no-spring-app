package com.playground.vacation.core.inventory.adapter.in;

import java.util.Objects;

import com.playground.vacation.core.inventory.adapter.in.dto.RegisterStockEntryRequest;
import com.playground.vacation.core.inventory.application.port.in.RegisterStockEntryUseCase;
import com.playground.vacation.core.inventory.application.port.in.RegisterStockEntryUseCase.RegisterStockEntryInput;
import com.playground.vacation.shared.adapter.in.http.ApiResponse;
import com.playground.vacation.shared.application.result.ResultType;

import io.javalin.http.Context;

public final class InventoryController {

  private final RegisterStockEntryUseCase registerStockEntryUseCase;

  public InventoryController(
      RegisterStockEntryUseCase registerStockEntryUseCase) {

    this.registerStockEntryUseCase = Objects.requireNonNull(
        registerStockEntryUseCase,
        "Register stock entry use case is required");
  }

  public void registerEntry(Context context) {
    var request = context.bodyAsClass(
        RegisterStockEntryRequest.class);

    var input = new RegisterStockEntryInput(
        request.productId(),
        request.userId(),
        request.quantity(),
        request.reason());

    var result = registerStockEntryUseCase.execute(input);

    if (result.isSuccess()) {
      context.status(201);
      context.json(
          ApiResponse.success(
              result.requiredData()));

      return;
    }

    context.status(
        toHttpStatus(result.type()));

    context.json(
        ApiResponse.failure(
            result.errors()));
  }

  private int toHttpStatus(
      ResultType resultType) {

    return switch (resultType) {
      case VALIDATION_ERROR -> 422;
      case CONFLICT -> 409;
      case NOT_FOUND -> 404;
      case SUCCESS -> 200;
    };
  }
}
