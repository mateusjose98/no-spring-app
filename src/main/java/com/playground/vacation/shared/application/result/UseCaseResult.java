package com.playground.vacation.shared.application.result;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.playground.vacation.shared.domain.validation.ValidationError;

public final class UseCaseResult<T> {

  private final T data;
  private final ResultType type;
  private final List<ValidationError> errors;

  private UseCaseResult(
      T data,
      ResultType type,
      List<ValidationError> errors) {
    this.data = data;
    this.type = Objects.requireNonNull(type);
    this.errors = List.copyOf(errors);
  }

  public static <T> UseCaseResult<T> success(T data) {
    return new UseCaseResult<>(
        Objects.requireNonNull(data),
        ResultType.SUCCESS,
        List.of());
  }

  public static <T> UseCaseResult<T> validationFailure(
      List<ValidationError> errors) {
    return failure(ResultType.VALIDATION_ERROR, errors);
  }

  public static <T> UseCaseResult<T> conflict(
      ValidationError error) {
    return failure(ResultType.CONFLICT, List.of(error));
  }

  public static <T> UseCaseResult<T> notFound(
      ValidationError error) {
    return failure(ResultType.NOT_FOUND, List.of(error));
  }

  public static <T> UseCaseResult<T> unauthorized(
      ValidationError error) {
    return failure(ResultType.UNAUTHORIZED, List.of(error));
  }

  public static <T> UseCaseResult<T> forbidden(
      ValidationError error) {
    return failure(ResultType.FORBIDDEN, List.of(error));
  }

  public static <T> UseCaseResult<T> failure(
      ResultType type,
      List<ValidationError> errors) {
    if (type == ResultType.SUCCESS) {
      throw new IllegalArgumentException(
          "Use success() for successful results");
    }

    if (errors == null || errors.isEmpty()) {
      throw new IllegalArgumentException(
          "A failed result must contain at least one error");
    }

    return new UseCaseResult<>(null, type, errors);
  }

  public boolean isSuccess() {
    return type == ResultType.SUCCESS;
  }

  public boolean isFailure() {
    return !isSuccess();
  }

  public Optional<T> data() {
    return Optional.ofNullable(data);
  }

  public T requiredData() {
    if (data == null) {
      throw new IllegalStateException(
          "The result does not contain data");
    }

    return data;
  }

  public ResultType type() {
    return type;
  }

  public List<ValidationError> errors() {
    return errors;
  }
}