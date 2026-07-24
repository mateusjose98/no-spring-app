package com.playground.vacation.core.users.domain.validation;

import com.playground.vacation.shared.domain.validation.ValidationNotification;

public final class UserValidator {

  private static final int MINIMUM_NAME_LENGTH = 3;
  private static final int MAXIMUM_NAME_LENGTH = 150;
  private static final int MAXIMUM_EMAIL_LENGTH = 200;

  private UserValidator() {
  }

  public static void validate(
      String name,
      String email,
      ValidationNotification notification) {
    validateName(name, notification);
    validateEmail(email, notification);
  }

  private static void validateName(
      String name,
      ValidationNotification notification) {
    if (name.isBlank()) {
      notification.add(
          "USER_NAME_REQUIRED",
          "name",
          "User name is required");
      return;
    }

    if (name.length() < MINIMUM_NAME_LENGTH) {
      notification.add(
          "USER_NAME_TOO_SHORT",
          "name",
          "User name must have at least %d characters"
              .formatted(MINIMUM_NAME_LENGTH));
    }

    if (name.length() > MAXIMUM_NAME_LENGTH) {
      notification.add(
          "USER_NAME_TOO_LONG",
          "name",
          "User name must have at most %d characters"
              .formatted(MAXIMUM_NAME_LENGTH));
    }
  }

  private static void validateEmail(
      String email,
      ValidationNotification notification) {
    if (email.isBlank()) {
      notification.add(
          "USER_EMAIL_REQUIRED",
          "email",
          "User email is required");
      return;
    }

    if (email.length() > MAXIMUM_EMAIL_LENGTH) {
      notification.add(
          "USER_EMAIL_TOO_LONG",
          "email",
          "User email must have at most %d characters"
              .formatted(MAXIMUM_EMAIL_LENGTH));
    }

    boolean invalidFormat = !email.contains("@")
        || email.startsWith("@")
        || email.endsWith("@");

    if (invalidFormat) {
      notification.add(
          "USER_EMAIL_INVALID",
          "email",
          "User email is invalid");
    }
  }
}
