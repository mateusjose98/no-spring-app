package com.playground.vacation.core.inventory.adapter.in;

import java.util.Objects;

import com.playground.vacation.core.inventory.adapter.in.dto.RegisterStockEntryRequest;
import com.playground.vacation.core.inventory.application.port.in.RegisterStockEntryUseCase;
import com.playground.vacation.core.inventory.application.port.in.RegisterStockEntryUseCase.RegisterStockEntryInput;
import com.playground.vacation.core.inventory.application.port.in.RegisterStockExitUseCase;
import com.playground.vacation.core.inventory.application.port.in.RegisterStockExitUseCase.RegisterStockExitInput;
import com.playground.vacation.core.inventory.adapter.in.dto.RegisterStockExitRequest;
import com.playground.vacation.shared.adapter.in.http.ApiResponse;
import com.playground.vacation.shared.application.result.ResultType;
import com.playground.vacation.shared.adapter.in.http.RequestActor;

import io.javalin.http.Context;

public final class InventoryController {

  private final RegisterStockEntryUseCase registerStockEntryUseCase;
  private final RegisterStockExitUseCase registerStockExitUseCase;

  public InventoryController(
      RegisterStockEntryUseCase registerStockEntryUseCase) {

    this(registerStockEntryUseCase, null);
  }

  public InventoryController(
      RegisterStockEntryUseCase registerStockEntryUseCase,
      RegisterStockExitUseCase registerStockExitUseCase) {

    this.registerStockEntryUseCase = Objects.requireNonNull(
        registerStockEntryUseCase,
        "Register stock entry use case is required");
    this.registerStockExitUseCase = registerStockExitUseCase;
  }

  public void registerExit(Context context) {
    var request = context.bodyAsClass(RegisterStockExitRequest.class);
    var result = Objects.requireNonNull(registerStockExitUseCase,
        "Register stock exit use case is required").execute(
            new RegisterStockExitInput(
                request.productId(), request.quantity(), request.reason(), RequestActor.required(context)));
    if (result.isSuccess()) {
      context.status(201);
      context.json(ApiResponse.success(result.requiredData()));
      return;
    }
    context.status(toHttpStatus(result.type()));
    context.json(ApiResponse.failure(result.errors()));
  }

  public void registerEntry(Context context) {
    var request = context.bodyAsClass(
        RegisterStockEntryRequest.class);

    var input = new RegisterStockEntryInput(
        request.productId(),
        request.quantity(),
        request.reason(),
        RequestActor.required(context));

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
      case UNAUTHORIZED -> 401;
      case FORBIDDEN -> 403;
      case SUCCESS -> 200;
    };
  }
}
