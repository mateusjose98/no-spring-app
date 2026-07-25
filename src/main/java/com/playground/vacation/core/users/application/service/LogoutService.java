package com.playground.vacation.core.users.application.service;

import java.util.List;
import java.util.Objects;

import com.playground.vacation.core.users.application.port.in.LogoutAllDevicesUseCase;
import com.playground.vacation.core.users.application.port.in.LogoutUseCase;
import com.playground.vacation.core.users.application.port.out.UserSessionRepository;
import com.playground.vacation.shared.application.result.UseCaseResult;
import com.playground.vacation.shared.domain.validation.ValidationError;

public final class LogoutService implements LogoutUseCase, LogoutAllDevicesUseCase {

  private final UserSessionRepository sessionRepository;

  public LogoutService(UserSessionRepository sessionRepository) {
    this.sessionRepository = Objects.requireNonNull(
        sessionRepository, "Session repository is required");
  }

  @Override
  public UseCaseResult<Boolean> execute(LogoutUseCase.LogoutInput input) {
    if (input == null || input.sessionId() == null) {
      return UseCaseResult.validationFailure(
          List.of(ValidationError.global(
              "LOGOUT_INPUT_REQUIRED", "Logout input is required")));
    }

    sessionRepository.revoke(input.sessionId(), "USER_LOGOUT");
    return UseCaseResult.success(Boolean.TRUE);
  }

  @Override
  public UseCaseResult<Boolean> execute(LogoutAllDevicesUseCase.LogoutAllInput input) {
    if (input == null || input.userId() == null) {
      return UseCaseResult.validationFailure(
          List.of(ValidationError.global(
              "LOGOUT_ALL_INPUT_REQUIRED", "Logout-all input is required")));
    }

    sessionRepository.revokeAll(input.userId(), "USER_LOGOUT_ALL_DEVICES");
    return UseCaseResult.success(Boolean.TRUE);
  }
}
