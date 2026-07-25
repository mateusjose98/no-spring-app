package com.playground.vacation.core.users.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.playground.vacation.core.users.application.port.in.RefreshTokenUseCase.RefreshInput;
import com.playground.vacation.core.users.application.port.out.UserRepository;
import com.playground.vacation.core.users.application.port.out.UserSessionRepository;
import com.playground.vacation.core.users.domain.model.User;
import com.playground.vacation.core.users.domain.model.UserAccountStatus;
import com.playground.vacation.core.users.domain.model.UserSession;
import com.playground.vacation.shared.application.result.ResultType;
import com.playground.vacation.shared.security.JwtKeyProvider;
import com.playground.vacation.shared.security.JwtTokenService;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

  @Mock
  private UserRepository userRepository;
  @Mock
  private UserSessionRepository sessionRepository;

  private RefreshTokenService service;
  private JwtTokenService jwtService;

  @BeforeEach
  void setUp() {
    var keyProvider = JwtKeyProvider.generate();
    jwtService = new JwtTokenService(
        keyProvider, "test-iss", "test-aud", 600L, Clock.systemUTC());

    service = new RefreshTokenService(
        userRepository, sessionRepository, jwtService, 7L);
  }

  @Test
  void shouldRefreshSuccessfully() {
    var rawToken = LoginService.generateRefreshToken();
    var hash = LoginService.hashToken(rawToken);
    var userId = UUID.randomUUID();
    var session = activeSession(userId, hash);
    var user = activeUser(userId);

    when(sessionRepository.findByRefreshTokenHash(hash)).thenReturn(Optional.of(session));
    when(userRepository.findById(userId)).thenReturn(Optional.of(user));
    when(sessionRepository.rotateRefreshToken(anyString(), any(UserSession.class))).thenReturn(
        new UserSessionRepository.RefreshTokenRotationResult(
            UserSessionRepository.RefreshTokenRotationResult.Status.ROTATED, session));

    var result = service.execute(new RefreshInput(rawToken, "1.2.3.4", "Agent"));

    assertTrue(result.isSuccess());
    assertNotNull(result.requiredData().accessToken());
    assertNotNull(result.requiredData().newRefreshToken());

    verify(sessionRepository).rotateRefreshToken(anyString(), any(UserSession.class));
  }

  @Test
  void shouldRevokeAllSessionsOnTokenReuse() {
    var rawToken = LoginService.generateRefreshToken();
    var hash = LoginService.hashToken(rawToken);
    var userId = UUID.randomUUID();
    // Session is already revoked (simulating prior rotation — token reuse)
    var revokedSession = activeSession(userId, hash).revoke("ROTATED");

    when(sessionRepository.findByRefreshTokenHash(hash)).thenReturn(Optional.of(revokedSession));

    var result = service.execute(new RefreshInput(rawToken, null, null));

    assertTrue(result.isFailure());
    assertEquals(ResultType.UNAUTHORIZED, result.type());
    assertEquals("SESSION_COMPROMISED", result.errors().getFirst().code());

    verify(sessionRepository).revokeAll(userId, "REFRESH_TOKEN_REUSE_DETECTED");
    verify(sessionRepository, never()).save(any());
  }

  @Test
  void shouldReturnUnauthorizedForExpiredSession() {
    var rawToken = LoginService.generateRefreshToken();
    var hash = LoginService.hashToken(rawToken);
    var expiredSession = expiredSession(UUID.randomUUID(), hash);

    when(sessionRepository.findByRefreshTokenHash(hash)).thenReturn(Optional.of(expiredSession));

    var result = service.execute(new RefreshInput(rawToken, null, null));

    assertTrue(result.isFailure());
    assertEquals(ResultType.UNAUTHORIZED, result.type());
  }

  @Test
  void shouldReturnUnauthorizedForUnknownToken() {
    when(sessionRepository.findByRefreshTokenHash(anyString())).thenReturn(Optional.empty());

    var result = service.execute(new RefreshInput(
        LoginService.generateRefreshToken(), null, null));

    assertTrue(result.isFailure());
    assertEquals(ResultType.UNAUTHORIZED, result.type());
  }

  @Test
  void shouldReturnUnauthorizedWhenInputIsNull() {
    var result = service.execute(null);
    assertTrue(result.isFailure());
    assertEquals(ResultType.UNAUTHORIZED, result.type());
  }

  private static UserSession activeSession(UUID userId, String hash) {
    return UserSession.create(
        userId, hash,
        Instant.now().plus(Duration.ofDays(7)).truncatedTo(ChronoUnit.MICROS),
        null, null);
  }

  private static UserSession expiredSession(UUID userId, String hash) {
    return UserSession.restore(
        UUID.randomUUID(), userId, hash,
        Instant.now().minus(Duration.ofDays(8)),
        Instant.now().minus(Duration.ofDays(1)), // already expired
        Instant.now().minus(Duration.ofDays(8)),
        null, null, null, null);
  }

  private static User activeUser(UUID id) {
    return User.restore(
        id, "User", "user@example.com",
        UserAccountStatus.ACTIVE, Set.of(),
        Instant.now(), null, null, 0);
  }
}
