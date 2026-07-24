package com.playground.vacation.core.users.application.service;

import java.util.List;
import java.util.Objects;

import com.playground.vacation.core.users.application.port.in.GetUserByIdOutput;
import com.playground.vacation.core.users.application.port.in.GetUserByIdUseCase;
import com.playground.vacation.core.users.application.port.out.UserRepository;
import com.playground.vacation.shared.application.result.UseCaseResult;
import com.playground.vacation.shared.domain.validation.ValidationError;

public final class GetUserByIdService
    implements GetUserByIdUseCase {

  private final UserRepository userRepository;

  public GetUserByIdService(
      UserRepository userRepository) {

    this.userRepository = Objects.requireNonNull(
        userRepository,
        "User repository is required");
  }

  @Override
  public UseCaseResult<GetUserByIdOutput> execute(
      GetUserByIdInput input) {

    if (input == null) {
      return UseCaseResult.validationFailure(
          List.of(
              ValidationError.global(
                  "GET_USER_BY_ID_INPUT_REQUIRED",
                  "Get user by id input is required")));
    }

    if (input.id() == null) {
      return UseCaseResult.validationFailure(
          List.of(
              ValidationError.field(
                  "USER_ID_REQUIRED",
                  "id",
                  "User id is required")));
    }

    return userRepository.findById(input.id())
        .map(user -> UseCaseResult.success(
            GetUserByIdOutput.from(user)))
        .orElseGet(() -> UseCaseResult.notFound(
            ValidationError.field(
                "USER_NOT_FOUND",
                "id",
                "User was not found")));
  }
}
