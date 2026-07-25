package com.playground.vacation;

import com.playground.vacation.bootstrap.ApplicationProperties;
import com.playground.vacation.bootstrap.DatabaseFactory;
import com.playground.vacation.bootstrap.JavalinFactory;
import com.playground.vacation.core.products.application.service.CreateProductService;
import com.playground.vacation.core.products.adapter.out.JdbiProductRepository;
import com.playground.vacation.core.supplier.adapter.in.SupplierController;
import com.playground.vacation.core.inventory.adapter.in.InventoryController;
import com.playground.vacation.core.inventory.adapter.out.JdbiInventoryUnitOfWork;
import com.playground.vacation.core.inventory.application.service.RegisterStockEntryService;
import com.playground.vacation.core.inventory.application.service.RegisterStockExitService;
import com.playground.vacation.core.products.adapter.in.ProductController;
import com.playground.vacation.core.supplier.adapter.out.JdbiSupplierRepository;
import com.playground.vacation.core.supplier.application.service.CreateSupplierService;
import com.playground.vacation.core.users.adapter.in.UserController;
import com.playground.vacation.core.users.adapter.out.JdbiUserRepository;
import com.playground.vacation.core.users.application.service.CreateUserService;
import com.playground.vacation.core.users.application.service.GetUserByIdService;

public final class Main {
        private Main() {
        }

        public static void main(String[] args) {
                var properties = ApplicationProperties.load();
                var database = DatabaseFactory.create(properties);
                var userRepository = new JdbiUserRepository(database.jdbi());
                var supplierRepository = new JdbiSupplierRepository(database.jdbi());
                var productRepository = new JdbiProductRepository(database.jdbi());
                var inventoryUnitOfWork = new JdbiInventoryUnitOfWork(
                                database.jdbi());
                var registerStockEntryService = new RegisterStockEntryService(
                                inventoryUnitOfWork);
                var registerStockExitService = new RegisterStockExitService(
                                inventoryUnitOfWork);
                var createUserService = new CreateUserService(userRepository);
                var getUserByIdService = new GetUserByIdService(userRepository);
                var createSupplierService = new CreateSupplierService(supplierRepository);
                var createProductService = new CreateProductService(productRepository, supplierRepository);

                var userController = new UserController(
                                createUserService, getUserByIdService);
                var supplierController = new SupplierController(createSupplierService);
                var productController = new ProductController(createProductService);
                var inventoryController = new InventoryController(
                                registerStockEntryService,
                                registerStockExitService);

                var app = JavalinFactory.create(
                                userController,
                                supplierController,
                                productController,
                                inventoryController,
                                properties);

                Runtime.getRuntime().addShutdownHook(
                                new Thread(() -> {
                                        app.stop();
                                        database.close();
                                }));

                app.start(properties.getInt("server.port", 8080));
        }
}
