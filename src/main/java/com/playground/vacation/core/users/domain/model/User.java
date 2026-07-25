package com.playground.vacation.core.users.domain.model;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import com.playground.vacation.core.users.domain.validation.UserValidator;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

import java.util.Optional;

public final class User {

  private final UUID id;
  private final String name;
  private final String email;
  private final boolean active;
  private final Set<UserPermission> permissions;
  private final Instant createdAt;

  private User(
      UUID id,
      String name,
      String email,
      boolean active,
      Set<UserPermission> permissions,
      Instant createdAt) {
    this.id = id;
    this.name = name;
    this.email = email;
    this.active = active;
    this.permissions = Set.copyOf(permissions);
    this.createdAt = createdAt;
  }

  public static Optional<User> create(
      String name,
      String email,
      ValidationNotification notification) {
    return create(name, email, Set.of(), notification);
  }

  public static Optional<User> create(
      String name,
      String email,
      Set<UserPermission> permissions,
      ValidationNotification notification) {
    String normalizedName = normalizeName(name);
    String normalizedEmail = normalizeEmail(email);
    Set<UserPermission> normalizedPermissions = normalizePermissions(permissions);

    UserValidator.validate(
        normalizedName,
        normalizedEmail,
        notification);

    if (notification.hasErrors()) {
      return Optional.empty();
    }

    return Optional.of(
        new User(
            UUID.randomUUID(),
            normalizedName,
            normalizedEmail,
            true,
            normalizedPermissions,
            Instant.now().truncatedTo(ChronoUnit.MICROS)));
  }

  public static User restore(
      UUID id,
      String name,
      String email,
      boolean active,
      Set<UserPermission> permissions,
      Instant createdAt) {
    return new User(
        id,
        name,
        email,
        active,
        normalizePermissions(permissions),
        createdAt);
  }

  public static User restore(
      UUID id,
      String name,
      String email,
      boolean active,
      Instant createdAt) {
    return restore(id, name, email, active, Set.of(), createdAt);
  }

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

  public UUID id() {
    return id;
  }

  public String name() {
    return name;
  }

  public String email() {
    return email;
  }

  public boolean active() {
    return active;
  }

  public Set<UserPermission> permissions() {
    return permissions;
  }

  public Instant createdAt() {
    return createdAt;
  }
}
