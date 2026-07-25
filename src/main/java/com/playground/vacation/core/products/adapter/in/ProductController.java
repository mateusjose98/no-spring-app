package com.playground.vacation.core.products.adapter.in;

import java.util.Objects;

import com.playground.vacation.core.products.adapter.in.dto.CreateProductRequest;
import com.playground.vacation.core.products.application.port.in.CreateProductUseCase;
import com.playground.vacation.core.products.application.port.in.CreateProductUseCase.CreateProductInput;
import com.playground.vacation.shared.adapter.in.http.ApiResponse;
import com.playground.vacation.shared.application.result.ResultType;
import com.playground.vacation.shared.adapter.in.http.RequestActor;

import io.javalin.http.Context;

public final class ProductController {

  private final CreateProductUseCase createProductUseCase;

  public ProductController(
      CreateProductUseCase createProductUseCase) {

    this.createProductUseCase = Objects.requireNonNull(
        createProductUseCase,
        "Create product use case is required");
  }

  public void create(Context context) {
    var request = context.bodyAsClass(
        CreateProductRequest.class);

    var input = new CreateProductInput(
        request.supplierId(),
        request.sku(),
        request.name(),
        request.description(),
        request.price(),
        RequestActor.required(context));

    var result = createProductUseCase.execute(input);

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
