package com.playground.vacation.core.users.domain.validation;

import com.playground.vacation.shared.domain.validation.ValidationNotification;

import java.util.Set;

public final class UserCredentialValidator {

  private static final int MINIMUM_PASSWORD_LENGTH = 8;
  private static final int MAXIMUM_PASSWORD_LENGTH = 128;

  private static final Set<String> COMMON_PASSWORDS = Set.of(
      "password", "12345678", "123456789", "qwerty123", "password1",
      "iloveyou", "admin123", "letmein1", "welcome1", "monkey123",
      "changeme", "passw0rd", "abc12345", "superman1", "trustno1");

  private UserCredentialValidator() {
  }

  public static void validatePassword(
      String password,
      ValidationNotification notification) {

    if (password == null || password.isEmpty()) {
      notification.add(
          "USER_PASSWORD_REQUIRED",
          "password",
          "Password is required");
      return;
    }

    if (password.length() < MINIMUM_PASSWORD_LENGTH) {
      notification.add(
          "USER_PASSWORD_TOO_SHORT",
          "password",
          "Password must have at least %d characters"
              .formatted(MINIMUM_PASSWORD_LENGTH));
    }

    if (password.length() > MAXIMUM_PASSWORD_LENGTH) {
      notification.add(
          "USER_PASSWORD_TOO_LONG",
          "password",
          "Password must have at most %d characters"
              .formatted(MAXIMUM_PASSWORD_LENGTH));
    }

    if (COMMON_PASSWORDS.contains(password.toLowerCase(java.util.Locale.ROOT))) {
      notification.add(
          "USER_PASSWORD_TOO_WEAK",
          "password",
          "Password is too common or weak");
    }
  }
}
