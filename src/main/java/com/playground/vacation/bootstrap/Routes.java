package com.playground.vacation.bootstrap;

import java.time.Instant;

import io.javalin.config.RoutesConfig;

public final class Routes {

  private Routes() {
  }

  public static void register(
      RoutesConfig routes,
      ApplicationInfo applicationInfo) {
    routes.get("/health", context -> context.json(
        new HealthResponse(
            "UP",
            applicationInfo.name(),
            applicationInfo.version())));
  }

  private record HealthResponse(
      String status,
      String application,
      String version,
      Instant timestamp) {

    private HealthResponse(
        String status,
        String application,
        String version) {
      this(
          status,
          application,
          version,
          Instant.now());
    }
  }
}