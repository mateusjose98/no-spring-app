package com.playground.vacation.shared.security;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tracks failed login attempts per email address with a rolling lockout window.
 * <p>
 * Intended for single-node use; for multi-node deployments, replace with a
 * distributed store.
 */
public final class LoginAttemptTracker {

  private record AttemptRecord(AtomicInteger count, Instant windowStart) {
  }

  private final ConcurrentHashMap<String, AttemptRecord> attempts = new ConcurrentHashMap<>();
  private final int maxAttempts;
  private final Duration lockoutDuration;

  public LoginAttemptTracker(int maxAttempts, Duration lockoutDuration) {
    if (maxAttempts <= 0) {
      throw new IllegalArgumentException("maxAttempts must be positive");
    }
    this.maxAttempts = maxAttempts;
    this.lockoutDuration = lockoutDuration;
  }

  /**
   * Returns {@code true} if the given email is NOT currently locked out and a
   * new attempt is permitted.
   */
  public boolean isAllowed(String email) {
    var record = attempts.get(normalise(email));
    if (record == null) {
      return true;
    }
    if (Instant.now().isAfter(record.windowStart().plus(lockoutDuration))) {
      attempts.remove(normalise(email));
      return true;
    }
    return record.count().get() < maxAttempts;
  }

  /** Registers a failed attempt for the given email. */
  public void recordFailure(String email) {
    var key = normalise(email);
    attempts.compute(key, (k, existing) -> {
      if (existing == null || Instant.now().isAfter(
          existing.windowStart().plus(lockoutDuration))) {
        var record = new AttemptRecord(new AtomicInteger(1), Instant.now());
        return record;
      }
      existing.count().incrementAndGet();
      return existing;
    });
  }

  /**
   * Clears the attempt counter for the given email (called on successful login).
   */
  public void clearAttempts(String email) {
    attempts.remove(normalise(email));
  }

  private static String normalise(String email) {
    return email == null ? "" : email.trim().toLowerCase(java.util.Locale.ROOT);
  }
}
