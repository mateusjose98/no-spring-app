package com.playground.vacation.core.users.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.playground.vacation.core.users.application.port.in.LoginUseCase.LoginInput;
import com.playground.vacation.core.users.application.port.out.UserRepository;
import com.playground.vacation.core.users.application.port.out.UserSessionRepository;
import com.playground.vacation.core.users.domain.model.User;
import com.playground.vacation.core.users.domain.model.UserAccountStatus;
import com.playground.vacation.core.users.domain.model.UserSession;
import com.playground.vacation.shared.application.result.ResultType;
import com.playground.vacation.shared.security.Argon2PasswordHasher;
import com.playground.vacation.shared.security.JwtKeyProvider;
import com.playground.vacation.shared.security.JwtTokenService;
import com.playground.vacation.shared.security.LoginAttemptTracker;

@ExtendWith(MockitoExtension.class)
class LoginServiceTest {

  @Mock
  private UserRepository userRepository;
  @Mock
  private UserSessionRepository sessionRepository;
  @Mock
  private Argon2PasswordHasher passwordHasher;

  private LoginService service;
  private JwtTokenService jwtService;

  @BeforeEach
  void setUp() {
    var keyProvider = JwtKeyProvider.generate();
    jwtService = new JwtTokenService(
        keyProvider, "test-iss", "test-aud", 600L, Clock.systemUTC());

    var tracker = new LoginAttemptTracker(5, Duration.ofMinutes(5));

    service = new LoginService(
        userRepository, sessionRepository, passwordHasher,
        jwtService, tracker, 7L);
  }

  @Test
  void shouldLoginSuccessfully() {
    var user = buildUser("john@example.com", "$argon2id$v=19$hash");
    when(userRepository.findByEmail("john@example.com")).thenReturn(Optional.of(user));
    when(passwordHasher.matches(any(), eq("$argon2id$v=19$hash"))).thenReturn(true);

    var result = service.execute(new LoginInput("john@example.com", "secret", null, null));

    assertTrue(result.isSuccess());
    var output = result.requiredData();
    assertNotNull(output.accessToken());
    assertNotNull(output.refreshToken());
    assertTrue(output.accessTokenExpiresInSeconds() > 0);
    assertTrue(output.refreshTokenExpiresInSeconds() > 0);

    verify(sessionRepository).save(any(UserSession.class));
  }

  @Test
  void shouldNormalizeEmailOnLogin() {
    var user = buildUser("john@example.com", "$argon2id$v=19$hash");
    when(userRepository.findByEmail("john@example.com")).thenReturn(Optional.of(user));
    when(passwordHasher.matches(any(), anyString())).thenReturn(true);

    var result = service.execute(new LoginInput("  JOHN@EXAMPLE.COM  ", "secret", null, null));

    assertTrue(result.isSuccess());
  }

  @Test
  void shouldReturnGenericErrorForUnknownEmail() {
    when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());

    var result = service.execute(new LoginInput("unknown@example.com", "secret", null, null));

    assertTrue(result.isFailure());
    assertEquals(ResultType.UNAUTHORIZED, result.type());
    assertEquals("INVALID_CREDENTIALS", result.errors().getFirst().code());
    verify(sessionRepository, never()).save(any());
  }

  @Test
  void shouldReturnGenericErrorForWrongPassword() {
    var user = buildUser("john@example.com", "$argon2id$hash");
    when(userRepository.findByEmail("john@example.com")).thenReturn(Optional.of(user));
    when(passwordHasher.matches(any(), anyString())).thenReturn(false);

    var result = service.execute(new LoginInput("john@example.com", "wrong", null, null));

    assertTrue(result.isFailure());
    assertEquals(ResultType.UNAUTHORIZED, result.type());
    assertEquals("INVALID_CREDENTIALS", result.errors().getFirst().code());
    verify(sessionRepository, never()).save(any());
  }

  @Test
  void shouldReturnGenericErrorForLockedAccount() {
    var user = buildLockedUser("locked@example.com", "$argon2id$hash");
    when(userRepository.findByEmail("locked@example.com")).thenReturn(Optional.of(user));
    when(passwordHasher.matches(any(), anyString())).thenReturn(true);

    var result = service.execute(new LoginInput("locked@example.com", "correct", null, null));

    assertTrue(result.isFailure());
    assertEquals(ResultType.UNAUTHORIZED, result.type());
    verify(sessionRepository, never()).save(any());
  }

  @Test
  void shouldBlockAfterMaxAttempts() {
    when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());

    // Exhaust the 5 allowed attempts.
    for (int i = 0; i < 5; i++) {
      service.execute(new LoginInput("attack@example.com", "wrong", null, null));
    }

    // 6th attempt should be blocked before even hitting the repository.
    var result = service.execute(new LoginInput("attack@example.com", "wrong", null, null));

    assertEquals(ResultType.UNAUTHORIZED, result.type());
  }

  @Test
  void shouldSaveSessionWithCorrectUserId() {
    var user = buildUser("john@example.com", "$argon2id$hash");
    when(userRepository.findByEmail("john@example.com")).thenReturn(Optional.of(user));
    when(passwordHasher.matches(any(), anyString())).thenReturn(true);

    service.execute(new LoginInput("john@example.com", "secret", "1.2.3.4", "TestAgent"));

    var captor = ArgumentCaptor.forClass(UserSession.class);
    verify(sessionRepository).save(captor.capture());

    var session = captor.getValue();
    assertEquals(user.id(), session.userId());
    assertEquals("1.2.3.4", session.ipAddress().orElse(null));
    assertTrue(session.isActive());
    assertTrue(session.expiresAt().isAfter(Instant.now()));
  }

  @Test
  void shouldReturnValidationFailureWhenInputIsNull() {
    var result = service.execute(null);
    assertTrue(result.isFailure());
    assertEquals(ResultType.VALIDATION_ERROR, result.type());
  }

  private static User buildUser(String email, String passwordHash) {
    return User.restore(
        java.util.UUID.randomUUID(), "John Doe", email,
        UserAccountStatus.ACTIVE, Set.of(),
        Instant.now(), passwordHash, null, 0);
  }

  private static User buildLockedUser(String email, String passwordHash) {
    return User.restore(
        java.util.UUID.randomUUID(), "Locked User", email,
        UserAccountStatus.LOCKED, Set.of(),
        Instant.now(), passwordHash, null, 0);
  }
}
