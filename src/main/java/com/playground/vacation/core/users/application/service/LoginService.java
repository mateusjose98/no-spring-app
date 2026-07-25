package com.playground.vacation.core.users.application.service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

import com.playground.vacation.core.users.application.port.in.LoginUseCase;
import com.playground.vacation.core.users.application.port.out.UserRepository;
import com.playground.vacation.core.users.application.port.out.UserSessionRepository;
import com.playground.vacation.core.users.domain.model.UserAccountStatus;
import com.playground.vacation.core.users.domain.model.UserSession;
import com.playground.vacation.shared.application.result.UseCaseResult;
import com.playground.vacation.shared.domain.validation.ValidationError;
import com.playground.vacation.shared.security.Argon2PasswordHasher;
import com.playground.vacation.shared.security.JwtTokenService;
import com.playground.vacation.shared.security.LoginAttemptTracker;

public final class LoginService implements LoginUseCase {

  private static final ValidationError INVALID_CREDENTIALS_ERROR = ValidationError.global(
      "INVALID_CREDENTIALS",
      "Email or password is incorrect");

  private final UserRepository userRepository;
  private final UserSessionRepository sessionRepository;
  private final Argon2PasswordHasher passwordHasher;
  private final JwtTokenService jwtTokenService;
  private final LoginAttemptTracker attemptTracker;
  private final long refreshTokenDays;

  public LoginService(
      UserRepository userRepository,
      UserSessionRepository sessionRepository,
      Argon2PasswordHasher passwordHasher,
      JwtTokenService jwtTokenService,
      LoginAttemptTracker attemptTracker,
      long refreshTokenDays) {

    this.userRepository = Objects.requireNonNull(
        userRepository, "User repository is required");
    this.sessionRepository = Objects.requireNonNull(
        sessionRepository, "Session repository is required");
    this.passwordHasher = Objects.requireNonNull(
        passwordHasher, "Password hasher is required");
    this.jwtTokenService = Objects.requireNonNull(
        jwtTokenService, "JWT token service is required");
    this.attemptTracker = Objects.requireNonNull(
        attemptTracker, "Attempt tracker is required");

    if (refreshTokenDays <= 0) {
      throw new IllegalArgumentException("refreshTokenDays must be positive");
    }
    this.refreshTokenDays = refreshTokenDays;
  }

  @Override
  public UseCaseResult<LoginOutput> execute(LoginInput input) {
    if (input == null) {
      return UseCaseResult.validationFailure(
          List.of(ValidationError.global(
              "LOGIN_INPUT_REQUIRED", "Login input is required")));
    }

    var email = input.email() == null
        ? ""
        : input.email().trim().toLowerCase(java.util.Locale.ROOT);

    // Rate limiting — respond with a generic error to avoid leaking information.
    if (!attemptTracker.isAllowed(email)) {
      return UseCaseResult.unauthorized(INVALID_CREDENTIALS_ERROR);
    }

    var userOpt = userRepository.findByEmail(email);
    if (userOpt.isEmpty()) {
      attemptTracker.recordFailure(email);
      return UseCaseResult.unauthorized(INVALID_CREDENTIALS_ERROR);
    }

    var user = userOpt.get();

    // Password verification — must happen even for inactive accounts to
    // prevent timing-based enumeration of valid emails.
    boolean passwordMatches = user.passwordHash()
        .map(hash -> passwordHasher.matches(
            input.password() == null ? new char[0] : input.password().toCharArray(),
            hash))
        .orElse(false);

    if (!passwordMatches) {
      attemptTracker.recordFailure(email);
      return UseCaseResult.unauthorized(INVALID_CREDENTIALS_ERROR);
    }

    // Only reveal account status AFTER password is verified.
    if (user.accountStatus() != UserAccountStatus.ACTIVE) {
      return UseCaseResult.unauthorized(INVALID_CREDENTIALS_ERROR);
    }

    attemptTracker.clearAttempts(email);

    // Create and persist the session.
    var rawRefreshToken = generateRefreshToken();
    var refreshTokenHash = hashToken(rawRefreshToken);
    var now = Instant.now().truncatedTo(ChronoUnit.MICROS);
    var expiresAt = now.plus(Duration.ofDays(refreshTokenDays));

    var session = UserSession.create(
        user.id(), refreshTokenHash, expiresAt,
        input.deviceInfo(), input.clientIp());

    sessionRepository.save(session);

    var accessToken = jwtTokenService.issue(
        user.id(), session.id(), user.sessionVersion());

    return UseCaseResult.success(new LoginOutput(
        accessToken,
        jwtTokenService.ttlSeconds(),
        rawRefreshToken,
        Duration.ofDays(refreshTokenDays).toSeconds()));
  }

  static String generateRefreshToken() {
    var rng = new SecureRandom();
    byte[] bytes = new byte[32];
    rng.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  static String hashToken(String rawToken) {
    try {
      var digest = MessageDigest.getInstance("SHA-256");
      byte[] hash = digest.digest(
          rawToken.getBytes(java.nio.charset.StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(hash);
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException("SHA-256 not available", exception);
    }
  }
}
