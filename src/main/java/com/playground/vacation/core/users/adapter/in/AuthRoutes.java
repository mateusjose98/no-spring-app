package com.playground.vacation.core.users.adapter.in;

import java.util.Objects;

import io.javalin.config.RoutesConfig;

public final class AuthRoutes {

  private AuthRoutes() {
  }

  public static void register(
      RoutesConfig routes,
      AuthController controller) {

    Objects.requireNonNull(routes, "Routes are required");
    Objects.requireNonNull(controller, "Auth controller is required");

    routes.post("/auth/login", controller::login);
    routes.post("/auth/refresh", controller::refresh);
    routes.post("/auth/logout", controller::logout);
    routes.post("/auth/logout/all", controller::logoutAll);
  }
}
