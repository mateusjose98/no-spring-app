package com.playground.vacation.core.users.application.port.in;

import com.playground.vacation.shared.application.result.UseCaseResult;

public interface RefreshTokenUseCase {

  UseCaseResult<RefreshOutput> execute(RefreshInput input);

  record RefreshInput(
      String rawRefreshToken,
      String clientIp,
      String deviceInfo) {
  }

  record RefreshOutput(
      String accessToken,
      long accessTokenExpiresInSeconds,
      String newRefreshToken,
      long refreshTokenExpiresInSeconds) {
  }
}
