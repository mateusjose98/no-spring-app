package com.playground.vacation.shared.security;

import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.JWTVerifier;

public final class JwtTokenService {
  private final Algorithm algorithm;
  private final JWTVerifier verifier;
  private final String issuer;
  private final String audience;
  private final long ttlSeconds;
  private final Clock clock;
  public JwtTokenService(String secret, String issuer, String audience, long ttlSeconds, Clock clock) {
    if (secret == null || secret.length() < 32) throw new IllegalArgumentException("JWT secret must have at least 32 characters");
    this.algorithm = Algorithm.HMAC256(secret); this.issuer = issuer; this.audience = audience; this.ttlSeconds = ttlSeconds; this.clock = clock;
    this.verifier = JWT.require(algorithm).withIssuer(issuer).withAudience(audience).build();
  }
  public String issue(UUID userId, UUID sessionId) {
    var now = clock.instant(); return JWT.create().withIssuer(issuer).withAudience(audience).withSubject(userId.toString()).withJWTId(UUID.randomUUID().toString()).withClaim("sid", sessionId.toString()).withIssuedAt(Date.from(now)).withNotBefore(Date.from(now)).withExpiresAt(Date.from(now.plusSeconds(ttlSeconds))).sign(algorithm);
  }
  public Principal verify(String token) {
    var decoded = verifier.verify(token); return new Principal(UUID.fromString(decoded.getSubject()), UUID.fromString(decoded.getClaim("sid").asString()), UUID.fromString(decoded.getId()), decoded.getExpiresAtAsInstant());
  }
  public record Principal(UUID userId, UUID sessionId, UUID tokenId, Instant expiresAt) { }
}
