package com.playground.vacation.bootstrap;

import java.time.Instant;

import io.javalin.config.RoutesConfig;

public final class Routes {

  private Routes() {
  }

  public static void register(RoutesConfig routes) {
    routes.get("/health", context -> context.json(new HealthResponse("UP")));
  }

  private record HealthResponse(String status, Instant timestamp) {
    HealthResponse(String status) {
      this(status, Instant.now());
    }
  }
}
