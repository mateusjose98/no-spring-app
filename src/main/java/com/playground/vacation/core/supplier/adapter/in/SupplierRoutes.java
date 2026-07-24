package com.playground.vacation.core.supplier.adapter.in;

import java.util.Objects;

import io.javalin.config.RoutesConfig;

public final class SupplierRoutes {

  private SupplierRoutes() {
  }

  public static void register(
      RoutesConfig routes,
      SupplierController controller) {

    Objects.requireNonNull(
        routes,
        "Routes are required");

    Objects.requireNonNull(
        controller,
        "Supplier controller is required");

    routes.post(
        "/suppliers",
        controller::create);
  }
}