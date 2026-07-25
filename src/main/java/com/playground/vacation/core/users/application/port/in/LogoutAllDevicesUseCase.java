package com.playground.vacation.core.users.application.port.in;

import com.playground.vacation.shared.application.result.UseCaseResult;

import java.util.UUID;

public interface LogoutAllDevicesUseCase {

  UseCaseResult<Boolean> execute(LogoutAllInput input);

  record LogoutAllInput(UUID userId) {
  }
}
