package com.playground.vacation.core.inventory.adapter.in;

import java.util.Objects;

import io.javalin.config.RoutesConfig;

public final class InventoryRoutes {

  private InventoryRoutes() {
  }

  public static void register(
      RoutesConfig routes,
      InventoryController controller) {

    Objects.requireNonNull(
        routes,
        "Routes are required");

    Objects.requireNonNull(
        controller,
        "Inventory controller is required");

    routes.post(
        "/inventory/entries",
        controller::registerEntry);
    routes.post(
        "/inventory/exits",
        controller::registerExit);
  }
}
