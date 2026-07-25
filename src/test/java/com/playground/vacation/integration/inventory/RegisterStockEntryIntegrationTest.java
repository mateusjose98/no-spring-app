package com.playground.vacation.integration.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.playground.vacation.bootstrap.ApplicationProperties;
import com.playground.vacation.bootstrap.DatabaseFactory;
import com.playground.vacation.bootstrap.DatabaseFactory.DatabaseComponents;
import com.playground.vacation.core.inventory.adapter.in.InventoryController;
import com.playground.vacation.core.inventory.adapter.in.InventoryRoutes;
import com.playground.vacation.core.inventory.adapter.out.JdbiInventoryUnitOfWork;
import com.playground.vacation.core.inventory.application.service.RegisterStockEntryService;
import com.playground.vacation.core.products.adapter.in.ProductController;
import com.playground.vacation.core.products.adapter.in.ProductRoutes;
import com.playground.vacation.core.products.adapter.out.JdbiProductRepository;
import com.playground.vacation.core.products.application.service.CreateProductService;
import com.playground.vacation.core.supplier.adapter.in.SupplierController;
import com.playground.vacation.core.supplier.adapter.in.SupplierRoutes;
import com.playground.vacation.core.supplier.adapter.out.JdbiSupplierRepository;
import com.playground.vacation.core.supplier.application.service.CreateSupplierService;
import com.playground.vacation.core.users.adapter.in.UserController;
import com.playground.vacation.core.users.adapter.in.UserRoutes;
import com.playground.vacation.core.users.adapter.out.JdbiUserRepository;
import com.playground.vacation.core.users.application.service.CreateUserService;
import com.playground.vacation.core.users.application.service.GetUserByIdService;
import com.playground.vacation.shared.adapter.in.http.RequestActor;
import com.playground.vacation.shared.application.security.Actor;
import com.playground.vacation.shared.application.security.AuthenticatedActor;
import com.playground.vacation.shared.application.security.SystemActor;
import com.playground.vacation.shared.security.Argon2PasswordHasher;

import io.javalin.Javalin;

class RegisterStockEntryIntegrationTest {

        private DatabaseComponents database;
        private Javalin app;
        private HttpClient httpClient;
        private ObjectMapper objectMapper;
        private Actor requestActor = SystemActor.STOCK_IMPORT;

        @BeforeEach
        void setUp() {
                var properties = ApplicationProperties.load();

                database = DatabaseFactory.create(properties);

                var supplierRepository = new JdbiSupplierRepository(database.jdbi());

                var createSupplierService = new CreateSupplierService(supplierRepository);

                var supplierController = new SupplierController(createSupplierService);

                var userRepository = new JdbiUserRepository(database.jdbi());

                var userController = new UserController(
                                new CreateUserService(userRepository, new Argon2PasswordHasher()),
                                new GetUserByIdService(userRepository));

                var productRepository = new JdbiProductRepository(database.jdbi());

                var createProductService = new CreateProductService(
                                productRepository,
                                supplierRepository);

                var productController = new ProductController(createProductService);

                var inventoryUnitOfWork = new JdbiInventoryUnitOfWork(database.jdbi());

                var registerStockEntryService = new RegisterStockEntryService(
                                inventoryUnitOfWork);

                var inventoryController = new InventoryController(
                                registerStockEntryService);

                app = Javalin.create(config -> {
                        config.routes.before(ctx -> RequestActor.set(ctx, requestActor));
                        SupplierRoutes.register(
                                        config.routes,
                                        supplierController);

                        UserRoutes.register(
                                        config.routes,
                                        userController);

                        ProductRoutes.register(
                                        config.routes,
                                        productController);

                        InventoryRoutes.register(
                                        config.routes,
                                        inventoryController);
                });

                app.start(0);

                httpClient = HttpClient.newHttpClient();
                objectMapper = new ObjectMapper();
        }

        @AfterEach
        void tearDown() {
                if (app != null) {
                        app.stop();
                }

                if (database != null) {
                        database.close();
                }
        }

        @Test
        void shouldCreateSupplierProductAndRegisterStockEntries()
                        throws Exception {

                var supplierId = createSupplier();
                var productId = createProduct(supplierId);
                var userId = createUser();

                var firstEntryResponse = registerStockEntry(
                                productId,
                                userId,
                                10,
                                "Initial stock");

                assertEquals(
                                201,
                                firstEntryResponse.statusCode());

                JsonNode firstEntryBody = objectMapper.readTree(
                                firstEntryResponse.body());

                assertTrue(
                                firstEntryBody.get("success").asBoolean());

                assertTrue(
                                firstEntryBody.get("errors").isEmpty());

                assertEquals(
                                productId.toString(),
                                firstEntryBody.at("/data/productId").asText());

                assertEquals(
                                userId.toString(),
                                firstEntryBody.at("/data/userId").asText());

                assertEquals(
                                10,
                                firstEntryBody.at("/data/quantityAdded").asLong());

                assertEquals(
                                10,
                                firstEntryBody.at("/data/currentQuantity").asLong());

                var firstMovementId = firstEntryBody
                                .at("/data/movementId")
                                .asText();

                assertFalse(firstMovementId.isBlank());

                assertEquals(
                                10,
                                findBalance(productId));

                assertEquals(
                                1,
                                countMovements(productId));

                assertEquals(
                                10,
                                findMovementQuantity(
                                                UUID.fromString(firstMovementId)));

                assertEquals(
                                userId,
                                findMovementUserId(
                                                UUID.fromString(firstMovementId)));

                var secondEntryResponse = registerStockEntry(
                                productId,
                                userId,
                                5,
                                "Stock replenishment");

                assertEquals(
                                201,
                                secondEntryResponse.statusCode());

                JsonNode secondEntryBody = objectMapper.readTree(
                                secondEntryResponse.body());

                assertEquals(
                                5,
                                secondEntryBody.at("/data/quantityAdded").asLong());

                assertEquals(
                                15,
                                secondEntryBody.at("/data/currentQuantity").asLong());

                assertEquals(
                                15,
                                findBalance(productId));

                assertEquals(
                                2,
                                countMovements(productId));
        }

        @Test
        void shouldReturnNotFoundWhenProductDoesNotExist()
                        throws Exception {

                var productId = UUID.randomUUID();

                var response = registerStockEntry(
                                productId,
                                UUID.randomUUID(),
                                10,
                                "Initial stock");

                assertEquals(
                                404,
                                response.statusCode());

                JsonNode body = objectMapper.readTree(
                                response.body());

                assertFalse(
                                body.get("success").asBoolean());

                assertTrue(
                                body.get("data").isNull());

                assertEquals(
                                "INVENTORY_PRODUCT_NOT_FOUND",
                                body.at("/errors/0/code").asText());

                assertEquals(
                                "productId",
                                body.at("/errors/0/field").asText());

                assertEquals(
                                0,
                                countMovements(productId));

                assertTrue(
                                balanceDoesNotExist(productId));
        }

        @Test
        void shouldReturnValidationErrorsForInvalidEntry()
                        throws Exception {

                var response = registerStockEntry(
                                null,
                                null,
                                0,
                                "");

                assertEquals(
                                422,
                                response.statusCode());

                JsonNode body = objectMapper.readTree(
                                response.body());

                assertFalse(
                                body.get("success").asBoolean());

                assertTrue(
                                body.get("data").isNull());

                assertEquals(
                                3,
                                body.get("errors").size());

                assertEquals(
                                "INVENTORY_PRODUCT_ID_REQUIRED",
                                body.at("/errors/0/code").asText());

                assertEquals(
                                "INVENTORY_QUANTITY_INVALID",
                                body.at("/errors/1/code").asText());

                assertEquals(
                                "INVENTORY_REASON_REQUIRED",
                                body.at("/errors/2/code").asText());
        }

        @Test
        void shouldReturnNotFoundWhenUserDoesNotExist()
                        throws Exception {

                var supplierId = createSupplier();
                var productId = createProduct(supplierId);

                var response = registerStockEntry(
                                productId,
                                UUID.randomUUID(),
                                10,
                                "Initial stock");

                assertEquals(404, response.statusCode());

                JsonNode body = objectMapper.readTree(response.body());

                assertEquals(
                                "INVENTORY_USER_NOT_FOUND",
                                body.at("/errors/0/code").asText());

                assertEquals(
                                "userId",
                                body.at("/errors/0/field").asText());

                assertEquals(0, countMovements(productId));
                assertTrue(balanceDoesNotExist(productId));
        }

        private UUID createSupplier() throws Exception {
                var suffix = UUID.randomUUID()
                                .toString()
                                .replace("-", "");

                var taxId = suffix
                                .replaceAll("\\D", "")
                                .concat("00000000000000")
                                .substring(0, 14);

                var email = "supplier-%s@example.com"
                                .formatted(suffix);

                var body = """
                                {
                                  "name": "Inventory Supplier",
                                  "taxId": "%s",
                                  "email": "%s"
                                }
                                """.formatted(taxId, email);

                var response = post(
                                "/suppliers",
                                body);

                assertEquals(
                                201,
                                response.statusCode(),
                                response.body());

                JsonNode responseBody = objectMapper.readTree(
                                response.body());

                return UUID.fromString(
                                responseBody.at("/data/id").asText());
        }

        private UUID createProduct(UUID supplierId)
                        throws Exception {

                var sku = "PRODUCT-%s".formatted(
                                UUID.randomUUID()
                                                .toString()
                                                .substring(0, 8)
                                                .toUpperCase());

                var body = """
                                {
                                  "supplierId": "%s",
                                  "sku": "%s",
                                  "name": "Inventory Product",
                                  "description": "Product used by the inventory integration test",
                                  "price": %s
                                }
                                """.formatted(
                                supplierId,
                                sku,
                                new BigDecimal("199.90"));

                var response = post(
                                "/products",
                                body);

                assertEquals(
                                201,
                                response.statusCode(),
                                response.body());

                JsonNode responseBody = objectMapper.readTree(
                                response.body());

                return UUID.fromString(
                                responseBody.at("/data/id").asText());
        }

        private UUID createUser() throws Exception {
                var email = "inventory-user-%s@example.com".formatted(
                                UUID.randomUUID());

                var body = """
                                {
                                  "name": "Inventory User",
                                  "email": "%s",
                                  "password": "password123"
                                }
                                """.formatted(email);

                var response = post("/users", body);

                assertEquals(201, response.statusCode(), response.body());

                JsonNode responseBody = objectMapper.readTree(response.body());

                return UUID.fromString(
                                responseBody.at("/data/id").asText());
        }

        private HttpResponse<String> registerStockEntry(
                        UUID productId,
                        UUID userId,
                        long quantity,
                        String reason) throws Exception {

                requestActor = userId == null
                                ? SystemActor.STOCK_IMPORT
                                : new AuthenticatedActor(userId, java.util.UUID.randomUUID(),
                                                java.util.Set.of("INVENTORY_WRITE"));

                var productIdJson = productId == null
                                ? "null"
                                : "\"%s\"".formatted(productId);

                var userIdJson = userId == null
                                ? "null"
                                : "\"%s\"".formatted(userId);

                var body = """
                                {
                                  "productId": %s,
                                  "userId": %s,
                                  "quantity": %d,
                                  "reason": "%s"
                                }
                                """.formatted(
                                productIdJson,
                                userIdJson,
                                quantity,
                                reason);

                return post(
                                "/inventory/entries",
                                body);
        }

        private HttpResponse<String> post(
                        String path,
                        String body) throws Exception {

                var request = HttpRequest.newBuilder()
                                .uri(uri(path))
                                .header(
                                                "Content-Type",
                                                "application/json")
                                .POST(
                                                HttpRequest.BodyPublishers.ofString(body))
                                .build();

                return httpClient.send(
                                request,
                                HttpResponse.BodyHandlers.ofString());
        }

        private long findBalance(UUID productId) {
                return database.jdbi().withHandle(handle -> handle.createQuery("""
                                SELECT quantity
                                FROM inventory_balances
                                WHERE product_id = :productId
                                """)
                                .bind("productId", productId)
                                .mapTo(long.class)
                                .one());
        }

        private boolean balanceDoesNotExist(UUID productId) {
                return database.jdbi().withHandle(handle -> handle.createQuery("""
                                SELECT COUNT(*)
                                FROM inventory_balances
                                WHERE product_id = :productId
                                """)
                                .bind("productId", productId)
                                .mapTo(long.class)
                                .one() == 0);
        }

        private long countMovements(UUID productId) {
                return database.jdbi().withHandle(handle -> handle.createQuery("""
                                SELECT COUNT(*)
                                FROM inventory_movements
                                WHERE product_id = :productId
                                """)
                                .bind("productId", productId)
                                .mapTo(long.class)
                                .one());
        }

        private long findMovementQuantity(UUID movementId) {
                return database.jdbi().withHandle(handle -> handle.createQuery("""
                                SELECT quantity
                                FROM inventory_movements
                                WHERE id = :movementId
                                """)
                                .bind("movementId", movementId)
                                .mapTo(long.class)
                                .one());
        }

        private UUID findMovementUserId(UUID movementId) {
                return database.jdbi().withHandle(handle -> handle.createQuery("""
                                SELECT user_id
                                FROM inventory_movements
                                WHERE id = :movementId
                                """)
                                .bind("movementId", movementId)
                                .mapTo(UUID.class)
                                .one());
        }

        private URI uri(String path) {
                return URI.create(
                                "http://localhost:%d%s"
                                                .formatted(app.port(), path));
        }
}
