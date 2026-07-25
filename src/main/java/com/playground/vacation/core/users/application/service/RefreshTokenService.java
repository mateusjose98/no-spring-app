package com.playground.vacation.core.users.application.service;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

import com.playground.vacation.core.users.application.port.in.RefreshTokenUseCase;
import com.playground.vacation.core.users.application.port.out.UserRepository;
import com.playground.vacation.core.users.application.port.out.UserSessionRepository;
import com.playground.vacation.core.users.domain.model.UserAccountStatus;
import com.playground.vacation.core.users.domain.model.UserSession;
import com.playground.vacation.shared.application.result.UseCaseResult;
import com.playground.vacation.shared.domain.validation.ValidationError;
import com.playground.vacation.shared.security.JwtTokenService;

public final class RefreshTokenService implements RefreshTokenUseCase {

  private static final ValidationError INVALID_TOKEN_ERROR = ValidationError.global(
      "INVALID_REFRESH_TOKEN",
      "Refresh token is invalid or has expired");

  private final UserRepository userRepository;
  private final UserSessionRepository sessionRepository;
  private final JwtTokenService jwtTokenService;
  private final long refreshTokenDays;

  public RefreshTokenService(
      UserRepository userRepository,
      UserSessionRepository sessionRepository,
      JwtTokenService jwtTokenService,
      long refreshTokenDays) {

    this.userRepository = Objects.requireNonNull(
        userRepository, "User repository is required");
    this.sessionRepository = Objects.requireNonNull(
        sessionRepository, "Session repository is required");
    this.jwtTokenService = Objects.requireNonNull(
        jwtTokenService, "JWT token service is required");

    if (refreshTokenDays <= 0) {
      throw new IllegalArgumentException("refreshTokenDays must be positive");
    }
    this.refreshTokenDays = refreshTokenDays;
  }

  @Override
  public UseCaseResult<RefreshOutput> execute(RefreshInput input) {
    if (input == null || input.rawRefreshToken() == null
        || input.rawRefreshToken().isBlank()) {
      return UseCaseResult.unauthorized(INVALID_TOKEN_ERROR);
    }

    var tokenHash = LoginService.hashToken(input.rawRefreshToken());
    var sessionOpt = sessionRepository.findByRefreshTokenHash(tokenHash);

    if (sessionOpt.isEmpty()) {
      return UseCaseResult.unauthorized(INVALID_TOKEN_ERROR);
    }

    var session = sessionOpt.get();

    // Detect refresh-token reuse (possible token theft).
    if (session.isRevoked()) {
      sessionRepository.revokeAll(
          session.userId(),
          "REFRESH_TOKEN_REUSE_DETECTED");
      return UseCaseResult.unauthorized(
          ValidationError.global(
              "SESSION_COMPROMISED",
              "Session was terminated due to suspicious activity"));
    }

    if (!session.isActive()) {
      return UseCaseResult.unauthorized(INVALID_TOKEN_ERROR);
    }

    var userOpt = userRepository.findById(session.userId());
    if (userOpt.isEmpty() || userOpt.get().accountStatus() != UserAccountStatus.ACTIVE) {
      return UseCaseResult.unauthorized(INVALID_TOKEN_ERROR);
    }

    var user = userOpt.get();

    var newRawToken = LoginService.generateRefreshToken();
    var newTokenHash = LoginService.hashToken(newRawToken);
    var expiresAt = Instant.now()
        .truncatedTo(ChronoUnit.MICROS)
        .plus(Duration.ofDays(refreshTokenDays));

    var newSession = UserSession.create(
        user.id(), newTokenHash, expiresAt,
        input.deviceInfo(), input.clientIp());
    var rotation = sessionRepository.rotateRefreshToken(tokenHash, newSession);
    if (rotation.status() == com.playground.vacation.core.users.application.port.out.UserSessionRepository.RefreshTokenRotationResult.Status.REVOKED) {
      sessionRepository.revokeAll(session.userId(), "REFRESH_TOKEN_REUSE_DETECTED");
      return UseCaseResult.unauthorized(ValidationError.global(
          "SESSION_COMPROMISED", "Session was terminated due to suspicious activity"));
    }
    if (rotation.status() != com.playground.vacation.core.users.application.port.out.UserSessionRepository.RefreshTokenRotationResult.Status.ROTATED) {
      return UseCaseResult.unauthorized(INVALID_TOKEN_ERROR);
    }

    var accessToken = jwtTokenService.issue(
        user.id(), newSession.id(), user.sessionVersion());

    return UseCaseResult.success(new RefreshOutput(
        accessToken,
        jwtTokenService.ttlSeconds(),
        newRawToken,
        Duration.ofDays(refreshTokenDays).toSeconds()));
  }
}
