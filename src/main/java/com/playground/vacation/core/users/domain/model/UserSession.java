package com.playground.vacation.core.users.domain.model;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class UserSession {

  private final UUID id;
  private final UUID userId;
  private final String refreshTokenHash;
  private final Instant createdAt;
  private final Instant expiresAt;
  private final Instant lastUsedAt;
  private final Instant revokedAt;
  private final String revocationReason;
  private final String deviceInfo;
  private final String ipAddress;

  private UserSession(
      UUID id,
      UUID userId,
      String refreshTokenHash,
      Instant createdAt,
      Instant expiresAt,
      Instant lastUsedAt,
      Instant revokedAt,
      String revocationReason,
      String deviceInfo,
      String ipAddress) {
    this.id = Objects.requireNonNull(id, "Session id is required");
    this.userId = Objects.requireNonNull(userId, "User id is required");
    this.refreshTokenHash = Objects.requireNonNull(refreshTokenHash, "Refresh token hash is required");
    this.createdAt = Objects.requireNonNull(createdAt, "Created at is required");
    this.expiresAt = Objects.requireNonNull(expiresAt, "Expires at is required");
    this.lastUsedAt = Objects.requireNonNull(lastUsedAt, "Last used at is required");
    this.revokedAt = revokedAt;
    this.revocationReason = revocationReason;
    this.deviceInfo = deviceInfo;
    this.ipAddress = ipAddress;
  }

  public static UserSession create(
      UUID userId,
      String refreshTokenHash,
      Instant expiresAt,
      String deviceInfo,
      String ipAddress) {

    var now = Instant.now().truncatedTo(ChronoUnit.MICROS);
    return new UserSession(
        UUID.randomUUID(),
        userId,
        refreshTokenHash,
        now,
        expiresAt,
        now,
        null,
        null,
        deviceInfo,
        ipAddress);
  }

  public static UserSession restore(
      UUID id,
      UUID userId,
      String refreshTokenHash,
      Instant createdAt,
      Instant expiresAt,
      Instant lastUsedAt,
      Instant revokedAt,
      String revocationReason,
      String deviceInfo,
      String ipAddress) {
    return new UserSession(
        id, userId, refreshTokenHash,
        createdAt, expiresAt, lastUsedAt,
        revokedAt, revocationReason, deviceInfo, ipAddress);
  }

  public UserSession revoke(String reason) {
    return new UserSession(
        id, userId, refreshTokenHash,
        createdAt, expiresAt, lastUsedAt,
        Instant.now().truncatedTo(ChronoUnit.MICROS),
        reason,
        deviceInfo, ipAddress);
  }

  public UserSession withLastUsedAt(Instant lastUsedAt) {
    return new UserSession(
        id, userId, refreshTokenHash,
        createdAt, expiresAt, lastUsedAt,
        revokedAt, revocationReason, deviceInfo, ipAddress);
  }

  public boolean isActive() {
    return revokedAt == null && Instant.now().isBefore(expiresAt);
  }

  public boolean isRevoked() {
    return revokedAt != null;
  }

  public UUID id() {
    return id;
  }

  public UUID userId() {
    return userId;
  }

  public String refreshTokenHash() {
    return refreshTokenHash;
  }

  public Instant createdAt() {
    return createdAt;
  }

  public Instant expiresAt() {
    return expiresAt;
  }

  public Instant lastUsedAt() {
    return lastUsedAt;
  }

  public Optional<Instant> revokedAt() {
    return Optional.ofNullable(revokedAt);
  }

  public Optional<String> revocationReason() {
    return Optional.ofNullable(revocationReason);
  }

  public Optional<String> deviceInfo() {
    return Optional.ofNullable(deviceInfo);
  }

  public Optional<String> ipAddress() {
    return Optional.ofNullable(ipAddress);
  }
}
