package com.playground.vacation.shared.domain.validation;

public record ValidationError(
    String code,
    String field,
    String message) {

  public ValidationError {
    if (code == null || code.isBlank()) {
      throw new IllegalArgumentException("Error code is required");
    }

    if (message == null || message.isBlank()) {
      throw new IllegalArgumentException("Error message is required");
    }
  }

  public static ValidationError field(
      String code,
      String field,
      String message) {
    return new ValidationError(code, field, message);
  }

  public static ValidationError global(
      String code,
      String message) {
    return new ValidationError(code, null, message);
  }
}
