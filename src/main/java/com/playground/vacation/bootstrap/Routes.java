package com.playground.vacation.bootstrap;

import java.time.Instant;

import io.javalin.config.RoutesConfig;

import java.util.Objects;

import com.playground.vacation.core.inventory.adapter.in.InventoryController;
import com.playground.vacation.core.products.adapter.in.ProductController;
import com.playground.vacation.core.products.adapter.in.ProductRoutes;
import com.playground.vacation.core.inventory.adapter.in.InventoryRoutes;
import com.playground.vacation.core.supplier.adapter.in.SupplierController;
import com.playground.vacation.core.users.adapter.in.AuthController;
import com.playground.vacation.core.users.adapter.in.AuthRoutes;
import com.playground.vacation.core.users.adapter.in.UserController;
import com.playground.vacation.core.users.adapter.in.UserRoutes;
import com.playground.vacation.core.supplier.adapter.in.SupplierRoutes;

public final class Routes {

    private Routes() {
    }

    public static void register(
            RoutesConfig routes,
            String applicationName,
            String applicationVersion,
            UserController userController,
            SupplierController supplierController,
            ProductController productController,
            InventoryController inventoryController,
            AuthController authController) {
        Objects.requireNonNull(routes, "Routes are required");
        Objects.requireNonNull(applicationName, "Application name is required");
        Objects.requireNonNull(applicationVersion, "Application version is required");

        registerHealthRoute(routes, applicationName, applicationVersion);
        AuthRoutes.register(routes, authController);
        UserRoutes.register(routes, userController);
        SupplierRoutes.register(routes, supplierController);
        ProductRoutes.register(routes, productController);
        InventoryRoutes.register(routes, inventoryController);
    }

    private static void registerHealthRoute(
            RoutesConfig routes,
            String applicationName,
            String applicationVersion) {
        routes.get(
                "/health",
                context -> context.json(
                        new HealthResponse(
                                "UP",
                                applicationName,
                                applicationVersion)));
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
            this(status, application, version, Instant.now());
        }
    }
}
