package com.playground.vacation.shared.domain.validation;

import java.util.ArrayList;
import java.util.List;

public final class ValidationNotification {

  private final List<ValidationError> errors = new ArrayList<>();

  public void add(
      String code,
      String field,
      String message) {
    errors.add(
        ValidationError.field(code, field, message));
  }

  public void add(ValidationError error) {
    errors.add(error);
  }

  public boolean hasErrors() {
    return !errors.isEmpty();
  }

  public boolean isValid() {
    return errors.isEmpty();
  }

  public List<ValidationError> errors() {
    return List.copyOf(errors);
  }
}
