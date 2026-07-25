package com.playground.vacation.shared.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.auth0.jwt.exceptions.JWTVerificationException;

class JwtTokenServiceTest {

  private JwtTokenService service;

  @BeforeEach
  void setUp() {
    var keyProvider = JwtKeyProvider.generate();
    service = new JwtTokenService(
        keyProvider,
        "test-issuer",
        "test-audience",
        600L,
        Clock.systemUTC());
  }

  @Test
  void shouldIssueAndVerifyToken() {
    var userId = UUID.randomUUID();
    var sessionId = UUID.randomUUID();
    var issuedAt = Instant.now();

    var token = service.issue(userId, sessionId, 0);

    assertNotNull(token);

    var principal = service.verify(token);

    assertEquals(userId, principal.userId());
    assertEquals(sessionId, principal.sessionId());
    assertNotNull(principal.tokenId());
    assertEquals(0, principal.sessionVersion());
    // expiresAt should be approximately 600 seconds after issuedAt
    assertTrue(principal.expiresAt().isAfter(issuedAt.plusSeconds(598)));
    assertTrue(principal.expiresAt().isBefore(issuedAt.plusSeconds(602)));
  }

  @Test
  void shouldIncludeSessionVersionInToken() {
    var token = service.issue(UUID.randomUUID(), UUID.randomUUID(), 3);
    var principal = service.verify(token);
    assertEquals(3, principal.sessionVersion());
  }

  @Test
  void shouldRejectExpiredToken() {
    var pastClock = Clock.fixed(
        Instant.parse("2020-01-01T00:00:00Z"), ZoneOffset.UTC);
    var oldService = new JwtTokenService(
        JwtKeyProvider.generate(),
        "test-issuer", "test-audience", 1L, pastClock);

    var expiredToken = oldService.issue(UUID.randomUUID(), UUID.randomUUID(), 0);

    assertThrows(JWTVerificationException.class, () -> service.verify(expiredToken));
  }

  @Test
  void shouldRejectTokenSignedWithDifferentKey() {
    var otherKeyProvider = JwtKeyProvider.generate();
    var otherService = new JwtTokenService(
        otherKeyProvider, "test-issuer", "test-audience", 600L,
        Clock.systemUTC());

    var foreignToken = otherService.issue(UUID.randomUUID(), UUID.randomUUID(), 0);

    assertThrows(JWTVerificationException.class, () -> service.verify(foreignToken));
  }

  @Test
  void shouldRejectTokenWithWrongIssuer() {
    var wrongIssuerService = new JwtTokenService(
        JwtKeyProvider.generate(),
        "wrong-issuer", "test-audience", 600L,
        Clock.systemUTC());

    var token = wrongIssuerService.issue(UUID.randomUUID(), UUID.randomUUID(), 0);

    assertThrows(JWTVerificationException.class, () -> service.verify(token));
  }

  @Test
  void shouldRejectTokenWithWrongAudience() {
    var wrongAudienceService = new JwtTokenService(
        JwtKeyProvider.generate(),
        "test-issuer", "wrong-audience", 600L,
        Clock.systemUTC());

    var token = wrongAudienceService.issue(UUID.randomUUID(), UUID.randomUUID(), 0);

    assertThrows(JWTVerificationException.class, () -> service.verify(token));
  }

  @Test
  void shouldRejectTamperedToken() {
    var token = service.issue(UUID.randomUUID(), UUID.randomUUID(), 0);
    var tampered = token.substring(0, token.lastIndexOf('.') + 1) + "invalidsignature";

    assertThrows(JWTVerificationException.class, () -> service.verify(tampered));
  }

  @Test
  void shouldRequireSecretOfMinLength() {
    assertThrows(IllegalArgumentException.class,
        () -> new JwtTokenService(
            JwtKeyProvider.generate(),
            "iss", "aud", 0L, Clock.systemUTC()));
  }
}
