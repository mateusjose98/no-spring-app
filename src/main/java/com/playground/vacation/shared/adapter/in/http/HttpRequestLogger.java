package com.playground.vacation.shared.adapter.in.http;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.javalin.config.JavalinConfig;

public final class HttpRequestLogger {

  private static final Logger LOGGER = LoggerFactory.getLogger(HttpRequestLogger.class);

  private HttpRequestLogger() {
  }

  public static void register(JavalinConfig config) {
    config.requestLogger.http((context, executionTimeMs) -> {
      LOGGER.info(
          "[{}] {} {} - {} ms",
          context.method(),
          resolveRoute(context),
          context.statusCode(),
          executionTimeMs);
    });
  }

  private static String resolveRoute(
      io.javalin.http.Context context) {

    var endpoint = context.endpoint();

    if (endpoint != null && endpoint.path != null) {
      return endpoint.path;
    }

    return context.path();
  }
}
