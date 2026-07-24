package com.playground.vacation.bootstrap;

import java.time.Instant;

import io.javalin.config.RoutesConfig;

import java.time.Instant;
import java.util.Objects;

import com.playground.vacation.core.users.adapter.in.UserController;
import com.playground.vacation.core.users.adapter.in.UserRoutes;

public final class Routes {

  private Routes() {
  }

  public static void register(
      RoutesConfig routes,
      ApplicationInfo applicationInfo,
      UserController userController) {
    Objects.requireNonNull(routes, "Routes are required");
    Objects.requireNonNull(
        applicationInfo,
        "Application info is required");

    registerHealthRoute(routes, applicationInfo);
    UserRoutes.register(routes, userController);
  }

  private static void registerHealthRoute(
      RoutesConfig routes,
      ApplicationInfo applicationInfo) {
    routes.get(
        "/health",
        context -> context.json(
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