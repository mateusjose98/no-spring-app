package com.playground.vacation.shared.adapter.in.http;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.core.JacksonException;
import com.playground.vacation.shared.domain.validation.ValidationError;

import io.javalin.config.RoutesConfig;
import io.javalin.http.BadRequestResponse;
import io.javalin.http.NotFoundResponse;

public final class GlobalExceptionHandler {

  private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  private GlobalExceptionHandler() {
  }

  public static void register(RoutesConfig routes) {
    routes.exception(
        JacksonException.class,
        (exception, context) -> {
          LOGGER.warn(
              "Invalid JSON request",
              exception);

          context.status(400);
          context.json(
              ApiResponse.failure(
                  List.of(
                      ValidationError.global(
                          "INVALID_REQUEST_BODY",
                          "Request body is invalid: one or more fields are missing or have invalid values"))));
        });

    routes.exception(
        BadRequestResponse.class,
        (exception, context) -> {
          LOGGER.warn(
              "Invalid HTTP request",
              exception);

          context.status(400);
          context.json(
              ApiResponse.failure(
                  List.of(
                      ValidationError.global(
                          "BAD_REQUEST",
                          "Request is invalid"))));
        });

    routes.exception(
        NotFoundResponse.class,
        (exception, context) -> {
          context.status(404);
          context.json(
              ApiResponse.failure(
                  List.of(
                      ValidationError.global(
                          "ROUTE_NOT_FOUND",
                          "Requested resource was not found"))));
        });

    routes.exception(
        Exception.class,
        (exception, context) -> {
          LOGGER.error(
              "Unhandled application error",
              exception);

          context.status(500);
          context.json(
              ApiResponse.failure(
                  List.of(
                      ValidationError.global(
                          "INTERNAL_SERVER_ERROR",
                          "An unexpected error occurred"))));
        });
  }
}