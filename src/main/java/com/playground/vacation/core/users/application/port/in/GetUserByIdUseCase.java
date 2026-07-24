package com.playground.vacation.core.users.application.port.in;

import java.util.UUID;

import com.playground.vacation.shared.application.result.UseCaseResult;

public interface GetUserByIdUseCase {

  UseCaseResult<GetUserByIdOutput> execute(
      GetUserByIdInput input);

  record GetUserByIdInput(UUID id) {
  }
}