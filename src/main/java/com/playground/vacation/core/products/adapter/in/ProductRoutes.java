package com.playground.vacation.core.products.adapter.in;

import java.util.Objects;

import io.javalin.config.RoutesConfig;

public final class ProductRoutes {

  private ProductRoutes() {
  }

  public static void register(
      RoutesConfig routes,
      ProductController controller) {

    Objects.requireNonNull(
        routes,
        "Routes are required");

    Objects.requireNonNull(
        controller,
        "Product controller is required");

    routes.post(
        "/products",
        controller::create);
  }
}