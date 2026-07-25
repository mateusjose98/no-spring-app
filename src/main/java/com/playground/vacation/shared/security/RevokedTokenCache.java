package com.playground.vacation.shared.security;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory store for revoked JWT IDs (jti).
 * <p>
 * Entries are removed lazily when their expiry time has passed.
 * This is sufficient for a single-node deployment; a distributed cache
 * (e.g. Redis) would be needed for multi-node setups.
 */
public final class RevokedTokenCache {

  private final ConcurrentHashMap<UUID, Instant> revokedTokens = new ConcurrentHashMap<>();

  /** Marks a token as revoked until its expiry instant. */
  public void revoke(UUID tokenId, Instant expiresAt) {
    revokedTokens.put(tokenId, expiresAt);
  }

  /**
   * Returns {@code true} if the token has been explicitly revoked and has not
   * yet expired.
   */
  public boolean isRevoked(UUID tokenId) {
    Instant expiresAt = revokedTokens.get(tokenId);
    if (expiresAt == null) {
      return false;
    }
    if (Instant.now().isAfter(expiresAt)) {
      revokedTokens.remove(tokenId);
      return false;
    }
    return true;
  }

  /** Removes all entries whose expiry time has passed. */
  public void evictExpired() {
    var now = Instant.now();
    revokedTokens.entrySet().removeIf(e -> now.isAfter(e.getValue()));
  }
}
