package com.playground.vacation.integration.products;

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
import com.playground.vacation.core.products.adapter.in.ProductController;
import com.playground.vacation.core.products.adapter.in.ProductRoutes;
import com.playground.vacation.core.products.adapter.out.JdbiProductRepository;
import com.playground.vacation.core.products.application.service.CreateProductService;
import com.playground.vacation.core.supplier.adapter.in.SupplierController;
import com.playground.vacation.core.supplier.adapter.in.SupplierRoutes;
import com.playground.vacation.core.supplier.adapter.out.JdbiSupplierRepository;
import com.playground.vacation.core.supplier.application.service.CreateSupplierService;

import io.javalin.Javalin;

class CreateProductIntegrationTest {

  private DatabaseComponents database;
  private JdbiProductRepository productRepository;
  private Javalin app;
  private HttpClient httpClient;
  private ObjectMapper objectMapper;

  @BeforeEach
  void setUp() {
    database = DatabaseFactory.create(ApplicationProperties.load());
    var supplierRepository = new JdbiSupplierRepository(database.jdbi());
    productRepository = new JdbiProductRepository(database.jdbi());
    var supplierController = new SupplierController(new CreateSupplierService(supplierRepository));
    var productController = new ProductController(new CreateProductService(productRepository, supplierRepository));
    app = Javalin.create(config -> {
      config.routes.before(ctx -> com.playground.vacation.shared.adapter.in.http.RequestActor.set(
          ctx, com.playground.vacation.shared.application.security.SystemActor.BOOTSTRAP));
      SupplierRoutes.register(config.routes, supplierController);
      ProductRoutes.register(config.routes, productController);
    });
    app.start(0);
    httpClient = HttpClient.newHttpClient();
    objectMapper = new ObjectMapper();
  }

  @AfterEach
  void tearDown() {
    if (app != null) app.stop();
    if (database != null) database.close();
  }

  @Test
  void shouldCreateAndPersistProduct() throws Exception {
    var supplierId = createSupplier();
    var sku = "PRODUCT-%s".formatted(UUID.randomUUID().toString().substring(0, 8).toUpperCase());

    var response = post("/products", productJson(supplierId, sku, "199.90"));

    assertEquals(201, response.statusCode());
    JsonNode body = objectMapper.readTree(response.body());
    assertTrue(body.at("/success").asBoolean());
    assertEquals(supplierId.toString(), body.at("/data/supplierId").asText());
    assertEquals(sku, body.at("/data/sku").asText());
    assertEquals(0, new BigDecimal("199.90").compareTo(body.at("/data/price").decimalValue()));
    assertTrue(productRepository.findBySku(sku).isPresent());
  }

  @Test
  void shouldReturnValidationFailureForInvalidProduct() throws Exception {
    var response = post("/products", """
        { "supplierId": null, "sku": "", "name": "", "description": "", "price": -1 }
        """);

    assertEquals(422, response.statusCode());
    JsonNode body = objectMapper.readTree(response.body());
    assertFalse(body.at("/success").asBoolean());
    assertEquals("PRODUCT_SUPPLIER_ID_REQUIRED", body.at("/errors/0/code").asText());
  }

  @Test
  void shouldReturnNotFoundWhenSupplierDoesNotExist() throws Exception {
    var response = post("/products", productJson(UUID.randomUUID(), "UNKNOWN-SUPPLIER", "10.00"));

    assertEquals(404, response.statusCode());
    assertEquals("PRODUCT_SUPPLIER_NOT_FOUND",
        objectMapper.readTree(response.body()).at("/errors/0/code").asText());
  }

  @Test
  void shouldReturnConflictForDuplicateSku() throws Exception {
    var supplierId = createSupplier();
    var sku = "DUPLICATE-%s".formatted(UUID.randomUUID().toString().substring(0, 8).toUpperCase());
    assertEquals(201, post("/products", productJson(supplierId, sku, "10.00")).statusCode());

    var response = post("/products", productJson(supplierId, sku, "10.00"));

    assertEquals(409, response.statusCode());
    assertEquals("PRODUCT_SKU_ALREADY_EXISTS",
        objectMapper.readTree(response.body()).at("/errors/0/code").asText());
  }

  private UUID createSupplier() throws Exception {
    var suffix = UUID.randomUUID().toString().replace("-", "");
    var taxId = (suffix.replaceAll("\\D", "") + "00000000000000").substring(0, 14);
    var body = """
        { "name": "Product Supplier", "taxId": "%s", "email": "supplier-%s@example.com" }
        """.formatted(taxId, suffix);
    var response = post("/suppliers", body);
    assertEquals(201, response.statusCode(), response.body());
    return UUID.fromString(objectMapper.readTree(response.body()).at("/data/id").asText());
  }

  private String productJson(UUID supplierId, String sku, String price) {
    return """
        { "supplierId": "%s", "sku": "%s", "name": "Product name", "description": "Description", "price": %s }
        """.formatted(supplierId, sku, new BigDecimal(price));
  }

  private HttpResponse<String> post(String path, String body) throws Exception {
    return httpClient.send(HttpRequest.newBuilder().uri(uri(path)).header("Content-Type", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
  }

  private URI uri(String path) {
    return URI.create("http://localhost:%d%s".formatted(app.port(), path));
  }
}
