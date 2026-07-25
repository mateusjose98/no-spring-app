package com.playground.vacation.core.users.application.port.in;

import com.playground.vacation.shared.application.result.UseCaseResult;

import java.util.UUID;

public interface LogoutUseCase {

  UseCaseResult<Boolean> execute(LogoutInput input);

  record LogoutInput(UUID sessionId) {
  }
}
