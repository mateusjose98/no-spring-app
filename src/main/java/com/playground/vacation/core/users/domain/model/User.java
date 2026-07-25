package com.playground.vacation.core.users.domain.model;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.playground.vacation.core.users.domain.validation.UserValidator;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

public final class User {

  private final UUID id;
  private final String name;
  private final String email;
  private final UserAccountStatus accountStatus;
  private final Set<UserPermission> permissions;
  private final Instant createdAt;
  private final String passwordHash;
  private final Instant lastPasswordChangedAt;
  private final int sessionVersion;

  private User(
      UUID id,
      String name,
      String email,
      UserAccountStatus accountStatus,
      Set<UserPermission> permissions,
      Instant createdAt,
      String passwordHash,
      Instant lastPasswordChangedAt,
      int sessionVersion) {
    this.id = id;
    this.name = name;
    this.email = email;
    this.accountStatus = accountStatus;
    this.permissions = Set.copyOf(permissions);
    this.createdAt = createdAt;
    this.passwordHash = passwordHash;
    this.lastPasswordChangedAt = lastPasswordChangedAt;
    this.sessionVersion = sessionVersion;
  }

  // --- Validation only (no creation) ---

  public static void validateFields(
      String name,
      String email,
      ValidationNotification notification) {
    UserValidator.validate(normalizeName(name), normalizeEmail(email), notification);
  }

  // --- Factory: create without password (domain tests / backward compat) ---

  public static Optional<User> create(
      String name,
      String email,
      ValidationNotification notification) {
    return create(name, email, Set.of(), null, notification);
  }

  public static Optional<User> create(
      String name,
      String email,
      Set<UserPermission> permissions,
      ValidationNotification notification) {
    return create(name, email, permissions, null, notification);
  }

  // --- Factory: create with password hash ---

  public static Optional<User> create(
      String name,
      String email,
      Set<UserPermission> permissions,
      String passwordHash,
      ValidationNotification notification) {

    String normalizedName = normalizeName(name);
    String normalizedEmail = normalizeEmail(email);
    Set<UserPermission> normalizedPermissions = normalizePermissions(permissions);

    UserValidator.validate(normalizedName, normalizedEmail, notification);

    if (notification.hasErrors()) {
      return Optional.empty();
    }

    var now = Instant.now().truncatedTo(ChronoUnit.MICROS);
    return Optional.of(
        new User(
            UUID.randomUUID(),
            normalizedName,
            normalizedEmail,
            UserAccountStatus.ACTIVE,
            normalizedPermissions,
            now,
            passwordHash,
            passwordHash != null ? now : null,
            0));
  }

  // --- Restore: from persistence (backward-compat boolean active) ---

  public static User restore(
      UUID id,
      String name,
      String email,
      boolean active,
      Set<UserPermission> permissions,
      Instant createdAt) {
    return restore(
        id, name, email,
        active ? UserAccountStatus.ACTIVE : UserAccountStatus.DISABLED,
        permissions, createdAt, null, null, 0);
  }

  public static User restore(
      UUID id,
      String name,
      String email,
      boolean active,
      Instant createdAt) {
    return restore(id, name, email, active, Set.of(), createdAt);
  }

  // --- Restore: from persistence (full fields) ---

  public static User restore(
      UUID id,
      String name,
      String email,
      UserAccountStatus accountStatus,
      Set<UserPermission> permissions,
      Instant createdAt,
      String passwordHash,
      Instant lastPasswordChangedAt,
      int sessionVersion) {
    return new User(
        id, name, email, accountStatus,
        normalizePermissions(permissions),
        createdAt, passwordHash, lastPasswordChangedAt, sessionVersion);
  }

  // --- Domain behaviour ---

  public User withIncrementedSessionVersion() {
    return new User(
        id, name, email, accountStatus, permissions,
        createdAt, passwordHash, lastPasswordChangedAt, sessionVersion + 1);
  }

  // --- Normalisation helpers ---

  private static String normalizeName(String name) {
    return name == null ? "" : name.trim();
  }

  private static String normalizeEmail(String email) {
    return email == null
        ? ""
        : email.trim().toLowerCase(Locale.ROOT);
  }

  private static Set<UserPermission> normalizePermissions(
      Set<UserPermission> permissions) {
    return permissions == null ? Set.of() : Set.copyOf(permissions);
  }

  // --- Accessors ---

  public UUID id() {
    return id;
  }

  public String name() {
    return name;
  }

  public String email() {
    return email;
  }

  /** Derived from accountStatus for backward compatibility. */
  public boolean active() {
    return accountStatus.isActive();
  }

  public UserAccountStatus accountStatus() {
    return accountStatus;
  }

  public Set<UserPermission> permissions() {
    return permissions;
  }

  public Instant createdAt() {
    return createdAt;
  }

  /** Returns the Argon2 hash; never expose through API outputs. */
  public Optional<String> passwordHash() {
    return Optional.ofNullable(passwordHash);
  }

  public Optional<Instant> lastPasswordChangedAt() {
    return Optional.ofNullable(lastPasswordChangedAt);
  }

  public int sessionVersion() {
    return sessionVersion;
  }

  public boolean hasPermission(UserPermission permission) {
    return permissions.contains(permission);
  }
}
