package com.playground.vacation.shared.adapter.in.http;

import java.util.List;

import com.playground.vacation.shared.domain.validation.ValidationError;

public record ApiResponse<T>(
    boolean success,
    T data,
    List<ValidationError> errors) {

  public static <T> ApiResponse<T> success(T data) {
    return new ApiResponse<>(
        true,
        data,
        List.of());
  }

  public static <T> ApiResponse<T> failure(
      List<ValidationError> errors) {
    return new ApiResponse<>(
        false,
        null,
        List.copyOf(errors));
  }
}
