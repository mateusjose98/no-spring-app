package com.playground.vacation;

import java.time.Clock;
import java.time.Duration;

import com.playground.vacation.bootstrap.AdminBootstrapper;
import com.playground.vacation.bootstrap.ApplicationProperties;
import com.playground.vacation.bootstrap.DatabaseFactory;
import com.playground.vacation.bootstrap.JavalinFactory;
import com.playground.vacation.bootstrap.SecurityFilter;
import com.playground.vacation.core.inventory.adapter.in.InventoryController;
import com.playground.vacation.core.inventory.adapter.out.JdbiInventoryUnitOfWork;
import com.playground.vacation.core.inventory.application.service.RegisterStockEntryService;
import com.playground.vacation.core.inventory.application.service.RegisterStockExitService;
import com.playground.vacation.core.products.adapter.in.ProductController;
import com.playground.vacation.core.products.adapter.out.JdbiProductRepository;
import com.playground.vacation.core.products.application.service.CreateProductService;
import com.playground.vacation.core.supplier.adapter.in.SupplierController;
import com.playground.vacation.core.supplier.adapter.out.JdbiSupplierRepository;
import com.playground.vacation.core.supplier.application.service.CreateSupplierService;
import com.playground.vacation.core.users.adapter.in.AuthController;
import com.playground.vacation.core.users.adapter.in.UserController;
import com.playground.vacation.core.users.adapter.out.JdbiUserRepository;
import com.playground.vacation.core.users.adapter.out.JdbiUserSessionRepository;
import com.playground.vacation.core.users.application.service.CreateUserService;
import com.playground.vacation.core.users.application.service.GetUserByIdService;
import com.playground.vacation.core.users.application.service.LoginService;
import com.playground.vacation.core.users.application.service.LogoutService;
import com.playground.vacation.core.users.application.service.RefreshTokenService;
import com.playground.vacation.shared.security.Argon2PasswordHasher;
import com.playground.vacation.shared.security.JwtKeyProvider;
import com.playground.vacation.shared.security.JwtTokenService;
import com.playground.vacation.shared.security.LoginAttemptTracker;
import com.playground.vacation.shared.security.RevokedTokenCache;

public final class Main {

        private Main() {
        }

        public static void main(String[] args) {
                var properties = ApplicationProperties.load();
                var database = DatabaseFactory.create(properties);

                // --- Repositories ---
                var userRepository = new JdbiUserRepository(database.jdbi());
                var supplierRepository = new JdbiSupplierRepository(database.jdbi());
                var productRepository = new JdbiProductRepository(database.jdbi());
                var inventoryUnitOfWork = new JdbiInventoryUnitOfWork(database.jdbi());
                var sessionRepository = new JdbiUserSessionRepository(database.jdbi());

                // --- Security infrastructure ---
                var passwordHasher = new Argon2PasswordHasher();
                var revokedTokenCache = new RevokedTokenCache();

                var keyProvider = JwtKeyProvider.fromBase64(
                                properties.get("security.jwt.private-key-base64", ""),
                                properties.get("security.jwt.public-key-base64", ""));

                var jwtService = new JwtTokenService(
                                keyProvider,
                                properties.getRequired("security.jwt.issuer"),
                                properties.getRequired("security.jwt.audience"),
                                properties.getLong("security.jwt.access-token-seconds", 600L),
                                Clock.systemUTC());

                var attemptTracker = new LoginAttemptTracker(
                                properties.getInt("security.login.max-attempts", 5),
                                Duration.ofSeconds(
                                                properties.getLong("security.login.lockout-seconds", 300L)));

                long refreshTokenDays = properties.getLong(
                                "security.jwt.refresh-token-days", 7L);

                // --- Auth services ---
                var loginService = new LoginService(
                                userRepository, sessionRepository, passwordHasher,
                                jwtService, attemptTracker, refreshTokenDays);

                var refreshTokenService = new RefreshTokenService(
                                userRepository, sessionRepository, jwtService, refreshTokenDays);

                var logoutService = new LogoutService(sessionRepository);

                // --- User services ---
                var createUserService = new CreateUserService(userRepository, passwordHasher);
                var getUserByIdService = new GetUserByIdService(userRepository);

                // --- Other services ---
                var createSupplierService = new CreateSupplierService(supplierRepository);
                var createProductService = new CreateProductService(productRepository, supplierRepository);
                var registerStockEntryService = new RegisterStockEntryService(inventoryUnitOfWork);
                var registerStockExitService = new RegisterStockExitService(inventoryUnitOfWork);

                // --- Controllers ---
                var userController = new UserController(createUserService, getUserByIdService);
                var supplierController = new SupplierController(createSupplierService);
                var productController = new ProductController(createProductService);
                var inventoryController = new InventoryController(
                                registerStockEntryService, registerStockExitService);

                boolean secureCookie = properties.getBoolean("server.secure-cookie", false);
                var authController = new AuthController(
                                loginService, refreshTokenService, logoutService, logoutService,
                                revokedTokenCache, refreshTokenDays, secureCookie);

                // --- Security filter ---
                var securityFilter = new SecurityFilter(
                                jwtService, sessionRepository, userRepository, revokedTokenCache);

                // --- Bootstrap admin ---
                AdminBootstrapper.provision(properties, userRepository, createUserService);

                // --- Start server ---
                var app = JavalinFactory.create(
                                userController, supplierController,
                                productController, inventoryController,
                                authController, securityFilter, properties);

                Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                        app.stop();
                        database.close();
                }));

                app.start(properties.getInt("server.port", 8080));
        }
}
