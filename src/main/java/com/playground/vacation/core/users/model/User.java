package com.playground.vacation.core.users.model;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

public class User {
  private static final int MINIMUM_NAME_LENGTH = 3;
  private static final int MAXIMUM_NAME_LENGTH = 150;
  private static final int MAXIMUM_EMAIL_LENGTH = 200;

  private final UUID id;
  private final String name;
  private final String email;
  private final boolean active;
  private final Instant createdAt;

  private User(
      UUID id,
      String name,
      String email,
      boolean active,
      Instant createdAt) {
    this.id = validateId(id);
    this.name = validateName(name);
    this.email = validateEmail(email);
    this.active = active;
    this.createdAt = validateCreatedAt(createdAt);
  }

  public static User create(String name, String email) {
    return new User(
        UUID.randomUUID(),
        name,
        email,
        true,
        Instant.now());
  }

  public static User restore(
      UUID id,
      String name,
      String email,
      boolean active,
      Instant createdAt) {
    return new User(
        id,
        name,
        email,
        active,
        createdAt);
  }

  public User deactivate() {
    if (!active) {
      return this;
    }

    return new User(
        id,
        name,
        email,
        false,
        createdAt);
  }

  public User activate() {
    if (active) {
      return this;
    }

    return new User(
        id,
        name,
        email,
        true,
        createdAt);
  }

  private static UUID validateId(UUID id) {
    if (id == null) {
      throw new IllegalArgumentException("User ID is required");
    }

    return id;
  }

  private static String validateName(String name) {
    String normalizedName = name == null ? "" : name.trim();

    if (normalizedName.length() < MINIMUM_NAME_LENGTH) {
      throw new IllegalArgumentException(
          "User name must have at least %d characters"
              .formatted(MINIMUM_NAME_LENGTH));
    }

    if (normalizedName.length() > MAXIMUM_NAME_LENGTH) {
      throw new IllegalArgumentException(
          "User name must have at most %d characters"
              .formatted(MAXIMUM_NAME_LENGTH));
    }

    return normalizedName;
  }

  private static String validateEmail(String email) {
    String normalizedEmail = email == null
        ? ""
        : email.trim().toLowerCase(Locale.ROOT);

    if (normalizedEmail.isBlank()
        || !normalizedEmail.contains("@")
        || normalizedEmail.startsWith("@")
        || normalizedEmail.endsWith("@")) {
      throw new IllegalArgumentException("User email is invalid");
    }

    if (normalizedEmail.length() > MAXIMUM_EMAIL_LENGTH) {
      throw new IllegalArgumentException(
          "User email must have at most %d characters"
              .formatted(MAXIMUM_EMAIL_LENGTH));
    }

    return normalizedEmail;
  }

  private static Instant validateCreatedAt(Instant createdAt) {
    if (createdAt == null) {
      throw new IllegalArgumentException(
          "User creation timestamp is required");
    }

    return createdAt;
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

  public Instant createdAt() {
    return createdAt;
  }
}
