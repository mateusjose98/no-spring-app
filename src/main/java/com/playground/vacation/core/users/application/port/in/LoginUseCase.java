package com.playground.vacation.core.users.application.port.in;

import com.playground.vacation.shared.application.result.UseCaseResult;

public interface LoginUseCase {

  UseCaseResult<LoginOutput> execute(LoginInput input);

  record LoginInput(
      String email,
      String password,
      String clientIp,
      String deviceInfo) {
  }

  record LoginOutput(
      String accessToken,
      long accessTokenExpiresInSeconds,
      String refreshToken,
      long refreshTokenExpiresInSeconds) {
  }
}
