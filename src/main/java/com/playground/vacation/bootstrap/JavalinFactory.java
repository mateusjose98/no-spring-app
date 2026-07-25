package com.playground.vacation.bootstrap;

import com.fasterxml.jackson.databind.SerializationFeature;
import com.playground.vacation.core.products.adapter.in.ProductController;
import com.playground.vacation.core.supplier.adapter.in.SupplierController;
import com.playground.vacation.core.users.adapter.in.UserController;
import com.playground.vacation.core.inventory.adapter.in.InventoryController;
import com.playground.vacation.shared.adapter.in.http.GlobalExceptionHandler;
import com.playground.vacation.shared.adapter.in.http.HttpRequestLogger;

import io.javalin.Javalin;
import io.javalin.json.JavalinJackson;

public final class JavalinFactory {

  private JavalinFactory() {
  }

  public static Javalin create(
      UserController userController,
      SupplierController supplierController,
      ProductController productController,
      InventoryController inventoryController,
      ApplicationProperties properties) {
    var jsonMapper = createJsonMapper();
    var applicationName = properties.getRequired(
        "application.name");
    var applicationVersion = properties.getRequired(
        "application.version");

    return Javalin.create(config -> {
      config.startup.showJavalinBanner = false;
      config.jsonMapper(jsonMapper);
      HttpRequestLogger.register(config);
      GlobalExceptionHandler.register(
          config.routes);
      Routes.register(
          config.routes,
          applicationName,
          applicationVersion,
          userController,
          supplierController,
          productController,
          inventoryController);
      HttpConfiguration.configure(config, properties);
    });
  }

  private static JavalinJackson createJsonMapper() {
    return new JavalinJackson()
        .updateMapper(mapper -> mapper.disable(
            SerializationFeature.WRITE_DATES_AS_TIMESTAMPS));
  }
}
