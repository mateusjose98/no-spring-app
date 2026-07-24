package com.playground.vacation.core.users.adapter.in;

import java.util.Objects;

import com.playground.vacation.core.users.adapter.in.dto.CreateUserRequest;
import com.playground.vacation.core.users.application.port.in.CreateUserUseCase;
import com.playground.vacation.core.users.application.port.in.CreateUserUseCase.CreateUserInput;
import com.playground.vacation.shared.adapter.in.http.ApiResponse;
import com.playground.vacation.shared.application.result.ResultType;

import io.javalin.http.Context;

public final class UserController {

  private final CreateUserUseCase createUserUseCase;

  public UserController(CreateUserUseCase createUserUseCase) {
    this.createUserUseCase = Objects.requireNonNull(
        createUserUseCase,
        "Create user use case is required");
  }

  public void create(Context context) {
    var request = context.bodyAsClass(
        CreateUserRequest.class);

    var input = new CreateUserInput(
        request.name(),
        request.email());

    var result = createUserUseCase.execute(input);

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
      case SUCCESS -> 200;
    };
  }
}