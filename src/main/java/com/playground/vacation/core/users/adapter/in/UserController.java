package com.playground.vacation.core.users.adapter.in;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.playground.vacation.core.users.adapter.in.dto.CreateUserRequest;
import com.playground.vacation.core.users.application.port.in.CreateUserUseCase;
import com.playground.vacation.core.users.application.port.in.CreateUserUseCase.CreateUserInput;
import com.playground.vacation.core.users.application.port.in.GetUserByIdUseCase;
import com.playground.vacation.core.users.application.port.in.GetUserByIdUseCase.GetUserByIdInput;
import com.playground.vacation.shared.adapter.in.http.ApiResponse;
import com.playground.vacation.shared.application.result.ResultType;
import com.playground.vacation.shared.domain.validation.ValidationError;
import com.playground.vacation.shared.security.JwtTokenService;

import io.javalin.http.Context;

public final class UserController {

  private final CreateUserUseCase createUserUseCase;
  private final GetUserByIdUseCase getUserByIdUseCase;

  public UserController(
      CreateUserUseCase createUserUseCase,
      GetUserByIdUseCase getUserByIdUseCase) {

    this.createUserUseCase = Objects.requireNonNull(
        createUserUseCase,
        "Create user use case is required");

    this.getUserByIdUseCase = Objects.requireNonNull(
        getUserByIdUseCase,
        "Get user by id use case is required");
  }

  public void getById(Context context) {
    var rawId = context.pathParam("id");

    final UUID id;

    try {
      id = UUID.fromString(rawId);
    } catch (IllegalArgumentException exception) {
      context.status(400);
      context.json(
          ApiResponse.failure(
              List.of(
                  ValidationError.field(
                      "USER_ID_INVALID",
                      "id",
                      "User id is invalid"))));

      return;
    }

    var result = getUserByIdUseCase.execute(
        new GetUserByIdInput(id));

    if (result.isSuccess()) {
      context.status(200);
      context.json(
          ApiResponse.success(result.requiredData()));

      return;
    }

    context.status(toHttpStatus(result.type()));
    context.json(
        ApiResponse.failure(result.errors()));
  }

  public void create(Context context) {
    var principal = (JwtTokenService.Principal) context.attribute("principal");
    var callerId = principal != null ? principal.userId() : null;

    var request = context.bodyAsClass(CreateUserRequest.class);

    var input = new CreateUserInput(
        request.name(),
        request.email(),
        request.password(),
        request.permissions() != null
            ? request.permissions()
            : java.util.Set.of(),
        callerId);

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
      case UNAUTHORIZED -> 401;
      case FORBIDDEN -> 403;
      case SUCCESS -> 200;
    };
  }
}
