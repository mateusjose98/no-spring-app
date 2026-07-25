package com.playground.vacation.core.supplier.adapter.in;

import java.util.Objects;

import com.playground.vacation.core.supplier.adapter.in.dto.CreateSupplierRequest;
import com.playground.vacation.core.supplier.application.port.in.CreateSupplierUseCase;
import com.playground.vacation.core.supplier.application.port.in.CreateSupplierUseCase.CreateSupplierInput;
import com.playground.vacation.shared.adapter.in.http.ApiResponse;
import com.playground.vacation.shared.application.result.ResultType;
import com.playground.vacation.shared.adapter.in.http.RequestActor;

import io.javalin.http.Context;

public final class SupplierController {

  private final CreateSupplierUseCase createSupplierUseCase;

  public SupplierController(
      CreateSupplierUseCase createSupplierUseCase) {

    this.createSupplierUseCase = Objects.requireNonNull(
        createSupplierUseCase,
        "Create supplier use case is required");
  }

  public void create(Context context) {
    var request = context.bodyAsClass(
        CreateSupplierRequest.class);

    var input = new CreateSupplierInput(
        request.name(),
        request.taxId(),
        request.email(),
        RequestActor.required(context));

    var result = createSupplierUseCase.execute(input);

    if (result.isSuccess()) {
      context.status(201);
      context.json(
          ApiResponse.success(result.requiredData()));

      return;
    }

    context.status(toHttpStatus(result.type()));
    context.json(
        ApiResponse.failure(result.errors()));
  }

  private int toHttpStatus(ResultType resultType) {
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
