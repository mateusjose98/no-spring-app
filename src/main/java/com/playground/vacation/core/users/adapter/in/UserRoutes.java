package com.playground.vacation.core.users.adapter.in;

import java.util.Objects;

import io.javalin.config.RoutesConfig;

public final class UserRoutes {

  private UserRoutes() {
  }

  public static void register(
      RoutesConfig routes,
      UserController controller) {
    Objects.requireNonNull(routes, "Routes are required");
    Objects.requireNonNull(
        controller,
        "User controller is required");

    routes.post("/users", controller::create);
    routes.get("/users/{id}", controller::getById);
  }
}