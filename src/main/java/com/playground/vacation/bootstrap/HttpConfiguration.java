package com.playground.vacation.bootstrap;

import io.javalin.config.JavalinConfig;

import java.util.Objects;

public final class HttpConfiguration {

  private static final long DEFAULT_MAX_REQUEST_SIZE = 1024L * 1024L;

  private HttpConfiguration() {
  }

  public static void configure(
      JavalinConfig config,
      ApplicationProperties properties) {

    Objects.requireNonNull(
        config,
        "Javalin config is required");

    Objects.requireNonNull(
        properties,
        "Application properties are required");

    configureRequestSize(config, properties);
    configureCors(config, properties);
  }

  private static void configureRequestSize(
      JavalinConfig config,
      ApplicationProperties properties) {

    long maxRequestSize = properties.getLong(
        "server.max-request-size-bytes",
        DEFAULT_MAX_REQUEST_SIZE);

    if (maxRequestSize <= 0) {
      throw new IllegalStateException(
          "server.max-request-size-bytes "
              + "must be greater than zero");
    }

    config.http.maxRequestSize = maxRequestSize;
  }

  private static void configureCors(
      JavalinConfig config,
      ApplicationProperties properties) {

    var allowedOrigins = properties.getList(
        "server.cors.allowed-origins");

    if (allowedOrigins.isEmpty()) {
      return;
    }

    boolean allowCredentials = properties.getBoolean(
        "server.cors.allow-credentials",
        false);

    config.bundledPlugins.enableCors(cors -> {
      cors.addRule(rule -> {
        allowedOrigins.forEach(rule::allowHost);
        rule.allowCredentials = allowCredentials;
      });
    });
  }
}