package com.playground.vacation.shared.security;

import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.Objects;
import java.util.UUID;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.JWTVerifier;

/**
 * Issues and verifies JWTs signed with Ed25519 (EdDSA).
 * <p>
 * Standard claims: {@code sub} (userId), {@code sid} (sessionId),
 * {@code jti} (unique token id), {@code sv} (sessionVersion), {@code iss},
 * {@code aud}, {@code iat}, {@code nbf}, {@code exp}.
 */
public final class JwtTokenService {

  private final Algorithm signingAlgorithm;
  private final Algorithm verifyingAlgorithm;
  private final JWTVerifier verifier;
  private final String issuer;
  private final String audience;
  private final long ttlSeconds;
  private final String keyId;
  private final Clock clock;

  public JwtTokenService(
      JwtKeyProvider keyProvider,
      String issuer,
      String audience,
      long ttlSeconds,
      Clock clock) {

    Objects.requireNonNull(keyProvider, "Key provider is required");
    this.issuer = Objects.requireNonNull(issuer, "Issuer is required");
    this.audience = Objects.requireNonNull(audience, "Audience is required");
    this.clock = Objects.requireNonNull(clock, "Clock is required");

    if (ttlSeconds <= 0) {
      throw new IllegalArgumentException("TTL must be positive");
    }
    this.ttlSeconds = ttlSeconds;
    this.keyId = keyProvider.keyId();

    // Signing needs both keys; verification needs only the public key.
    this.signingAlgorithm = Algorithm.ECDSA256(keyProvider.publicKey(), keyProvider.privateKey());
    this.verifyingAlgorithm = Algorithm.ECDSA256(keyProvider.publicKey(), null);

    this.verifier = JWT.require(verifyingAlgorithm)
        .withIssuer(issuer)
        .withAudience(audience)
        .build();
  }

  /** Issues a signed access token. */
  public String issue(UUID userId, UUID sessionId, int sessionVersion) {
    var now = clock.instant();
    return JWT.create()
        .withKeyId(keyId)
        .withIssuer(issuer)
        .withAudience(audience)
        .withSubject(userId.toString())
        .withJWTId(UUID.randomUUID().toString())
        .withClaim("sid", sessionId.toString())
        .withClaim("sv", sessionVersion)
        .withIssuedAt(Date.from(now))
        .withNotBefore(Date.from(now))
        .withExpiresAt(Date.from(now.plusSeconds(ttlSeconds)))
        .sign(signingAlgorithm);
  }

  /**
   * Verifies a token and returns its principal.
   *
   * @throws JWTVerificationException if the token is invalid, expired, or has a
   *                                  wrong issuer/audience/algorithm.
   */
  public Principal verify(String token) {
    var decoded = verifier.verify(token);
    return new Principal(
        UUID.fromString(decoded.getSubject()),
        UUID.fromString(decoded.getClaim("sid").asString()),
        UUID.fromString(decoded.getId()),
        decoded.getExpiresAtAsInstant(),
        decoded.getClaim("sv").asInt());
  }

  public long ttlSeconds() {
    return ttlSeconds;
  }

  /**
   * Immutable principal extracted from a verified JWT.
   *
   * @param userId         the authenticated user
   * @param sessionId      the session this token belongs to ({@code sid} claim)
   * @param tokenId        unique token identifier ({@code jti} claim)
   * @param expiresAt      token expiry
   * @param sessionVersion value of the {@code sv} claim
   */
  public record Principal(
      UUID userId,
      UUID sessionId,
      UUID tokenId,
      Instant expiresAt,
      int sessionVersion) {
  }
}
