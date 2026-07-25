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
import com.playground.vacation.core.inventory.application.service.RegisterStockExitService;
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

class RegisterStockExitIntegrationTest {

  private DatabaseComponents database;
  private Javalin app;
  private HttpClient httpClient;
  private ObjectMapper objectMapper;
  private Actor requestActor = SystemActor.STOCK_IMPORT;

  @BeforeEach
  void setUp() {
    database = DatabaseFactory.create(ApplicationProperties.load());
    var supplierRepository = new JdbiSupplierRepository(database.jdbi());
    var userRepository = new JdbiUserRepository(database.jdbi());
    var productRepository = new JdbiProductRepository(database.jdbi());
    var inventoryUnitOfWork = new JdbiInventoryUnitOfWork(database.jdbi());
    app = Javalin.create(config -> {
      config.routes.before(ctx -> RequestActor.set(ctx, requestActor));
      SupplierRoutes.register(config.routes, new SupplierController(new CreateSupplierService(supplierRepository)));
      UserRoutes.register(config.routes, new UserController(
          new CreateUserService(userRepository, new Argon2PasswordHasher()), new GetUserByIdService(userRepository)));
      ProductRoutes.register(config.routes,
          new ProductController(new CreateProductService(productRepository, supplierRepository)));
      InventoryRoutes.register(config.routes, new InventoryController(
          new RegisterStockEntryService(inventoryUnitOfWork), new RegisterStockExitService(inventoryUnitOfWork)));
    });
    app.start(0);
    httpClient = HttpClient.newHttpClient();
    objectMapper = new ObjectMapper();
  }

  @AfterEach
  void tearDown() {
    if (app != null)
      app.stop();
    if (database != null)
      database.close();
  }

  @Test
  void shouldRegisterExitAndPersistReducedBalance() throws Exception {
    var productId = createProduct(createSupplier());
    var userId = createUser();
    assertEquals(201, inventoryPost("/inventory/entries", productId, userId, 10, "Initial stock").statusCode());

    var response = inventoryPost("/inventory/exits", productId, userId, 4, "Sale");

    assertEquals(201, response.statusCode());
    JsonNode body = objectMapper.readTree(response.body());
    assertTrue(body.at("/success").asBoolean());
    assertEquals(4, body.at("/data/quantityRemoved").asLong());
    assertEquals(6, body.at("/data/currentQuantity").asLong());
    assertEquals(6, balance(productId));
    assertEquals(1, movements(productId, "EXIT"));
  }

  @Test
  void shouldNotChangeDatabaseWhenExitExceedsStock() throws Exception {
    var productId = createProduct(createSupplier());
    var userId = createUser();
    assertEquals(201, inventoryPost("/inventory/entries", productId, userId, 3, "Initial stock").statusCode());

    var response = inventoryPost("/inventory/exits", productId, userId, 4, "Sale");

    assertEquals(422, response.statusCode());
    JsonNode body = objectMapper.readTree(response.body());
    assertFalse(body.at("/success").asBoolean());
    assertEquals("INVENTORY_INSUFFICIENT_STOCK", body.at("/errors/0/code").asText());
    assertEquals(3, balance(productId));
    assertEquals(0, movements(productId, "EXIT"));
  }

  @Test
  void shouldReturnNotFoundForUnknownUserWithoutChangingStock() throws Exception {
    var productId = createProduct(createSupplier());
    var userId = createUser();
    assertEquals(201, inventoryPost("/inventory/entries", productId, userId, 3, "Initial stock").statusCode());

    var response = inventoryPost("/inventory/exits", productId, UUID.randomUUID(), 1, "Sale");

    assertEquals(404, response.statusCode());
    assertEquals("INVENTORY_USER_NOT_FOUND", objectMapper.readTree(response.body()).at("/errors/0/code").asText());
    assertEquals(3, balance(productId));
  }

  private UUID createSupplier() throws Exception {
    var suffix = UUID.randomUUID().toString().replace("-", "");
    var taxId = (suffix.replaceAll("\\D", "") + "00000000000000").substring(0, 14);
    var response = post("/suppliers", """
        { "name": "Inventory Supplier", "taxId": "%s", "email": "supplier-%s@example.com" }
        """.formatted(taxId, suffix));
    assertEquals(201, response.statusCode(), response.body());
    return UUID.fromString(objectMapper.readTree(response.body()).at("/data/id").asText());
  }

  private UUID createProduct(UUID supplierId) throws Exception {
    var sku = "EXIT-%s".formatted(UUID.randomUUID().toString().substring(0, 8).toUpperCase());
    var response = post("/products", """
        { "supplierId": "%s", "sku": "%s", "name": "Inventory product", "description": "Description", "price": %s }
        """.formatted(supplierId, sku, new BigDecimal("10.00")));
    assertEquals(201, response.statusCode(), response.body());
    return UUID.fromString(objectMapper.readTree(response.body()).at("/data/id").asText());
  }

  private UUID createUser() throws Exception {
    var response = post("/users", """
        { "name": "Inventory User", "email": "user-%s@example.com", "password": "Inventory123!" }
        """.formatted(UUID.randomUUID()));
    assertEquals(201, response.statusCode(), response.body());
    return UUID.fromString(objectMapper.readTree(response.body()).at("/data/id").asText());
  }

  private HttpResponse<String> inventoryPost(String path, UUID productId, UUID userId, long quantity, String reason)
      throws Exception {
    requestActor = userId == null
        ? SystemActor.STOCK_IMPORT
        : new AuthenticatedActor(userId, java.util.UUID.randomUUID(), java.util.Set.of("INVENTORY_WRITE"));
    return post(path, """
        { "productId": "%s", "userId": "%s", "quantity": %d, "reason": "%s" }
        """.formatted(productId, userId, quantity, reason));
  }

  private HttpResponse<String> post(String path, String body) throws Exception {
    return httpClient.send(HttpRequest.newBuilder().uri(uri(path)).header("Content-Type", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
  }

  private long balance(UUID productId) {
    return database.jdbi().withHandle(handle -> handle.createQuery(
        "SELECT quantity FROM inventory_balances WHERE product_id = :productId")
        .bind("productId", productId).mapTo(long.class).one());
  }

  private long movements(UUID productId, String type) {
    return database.jdbi().withHandle(handle -> handle.createQuery(
        "SELECT COUNT(*) FROM inventory_movements WHERE product_id = :productId AND movement_type = :type")
        .bind("productId", productId).bind("type", type).mapTo(long.class).one());
  }

  private URI uri(String path) {
    return URI.create("http://localhost:%d%s".formatted(app.port(), path));
  }
}
