package com.playground.vacation.integration.supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import com.playground.vacation.core.supplier.adapter.in.SupplierController;
import com.playground.vacation.core.supplier.adapter.in.SupplierRoutes;
import com.playground.vacation.core.supplier.adapter.out.JdbiSupplierRepository;
import com.playground.vacation.core.supplier.application.service.CreateSupplierService;

import io.javalin.Javalin;

class CreateSupplierIntegrationTest {

  private DatabaseComponents database;
  private JdbiSupplierRepository supplierRepository;
  private Javalin app;
  private HttpClient httpClient;
  private ObjectMapper objectMapper;

  @BeforeEach
  void setUp() {
    var properties = ApplicationProperties.load();

    database = DatabaseFactory.create(properties);

    supplierRepository = new JdbiSupplierRepository(
        database.jdbi());

    var createSupplierService = new CreateSupplierService(supplierRepository);

    var supplierController = new SupplierController(createSupplierService);

    app = Javalin.create(config -> {
      config.routes.before(ctx -> com.playground.vacation.shared.adapter.in.http.RequestActor.set(
          ctx, com.playground.vacation.shared.application.security.SystemActor.BOOTSTRAP));
      SupplierRoutes.register(config.routes, supplierController);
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
  void shouldCreateAndPersistSupplier() throws Exception {
    var suffix = UUID.randomUUID().toString();

    var taxId = numericTaxId();
    var email = "supplier-%s@example.com".formatted(suffix);

    var response = postSupplier(
        "Acme Supplies",
        taxId,
        email);

    assertEquals(201, response.statusCode());

    JsonNode body = objectMapper.readTree(response.body());

    assertTrue(body.get("success").asBoolean());
    assertTrue(body.get("errors").isEmpty());

    assertEquals(
        "Acme Supplies",
        body.at("/data/name").asText());

    assertEquals(
        taxId,
        body.at("/data/taxId").asText());

    assertEquals(
        email,
        body.at("/data/email").asText());

    assertTrue(
        body.at("/data/active").asBoolean());

    var persistedSupplier = supplierRepository
        .findByTaxId(taxId)
        .orElseThrow();

    assertEquals(
        "Acme Supplies",
        persistedSupplier.name());

    assertEquals(
        email,
        persistedSupplier.email());
  }

  @Test
  void shouldReturnValidationErrors() throws Exception {
    var response = postSupplier(
        "",
        "123",
        "invalid-email");

    assertEquals(422, response.statusCode());

    JsonNode body = objectMapper.readTree(response.body());

    assertFalse(body.get("success").asBoolean());
    assertTrue(body.get("data").isNull());
    assertEquals(3, body.get("errors").size());

    assertEquals(
        "SUPPLIER_NAME_REQUIRED",
        body.at("/errors/0/code").asText());

    assertEquals(
        "SUPPLIER_TAX_ID_INVALID",
        body.at("/errors/1/code").asText());

    assertEquals(
        "SUPPLIER_EMAIL_INVALID",
        body.at("/errors/2/code").asText());
  }

  @Test
  void shouldReturnConflictWhenTaxIdAlreadyExists()
      throws Exception {

    var taxId = numericTaxId();

    var firstResponse = postSupplier(
        "First Supplier",
        taxId,
        "first-%s@example.com".formatted(UUID.randomUUID()));

    assertEquals(201, firstResponse.statusCode());

    var secondResponse = postSupplier(
        "Second Supplier",
        taxId,
        "second-%s@example.com".formatted(UUID.randomUUID()));

    assertEquals(409, secondResponse.statusCode());

    JsonNode body = objectMapper.readTree(
        secondResponse.body());

    assertEquals(
        "SUPPLIER_TAX_ID_ALREADY_EXISTS",
        body.at("/errors/0/code").asText());

    assertEquals(
        "taxId",
        body.at("/errors/0/field").asText());
  }

  @Test
  void shouldReturnConflictWhenEmailAlreadyExists()
      throws Exception {

    var email = "duplicate-%s@example.com"
        .formatted(UUID.randomUUID());

    var firstResponse = postSupplier(
        "First Supplier",
        numericTaxId(),
        email);

    assertEquals(201, firstResponse.statusCode());

    var secondResponse = postSupplier(
        "Second Supplier",
        numericTaxId(),
        email);

    assertEquals(409, secondResponse.statusCode());

    JsonNode body = objectMapper.readTree(
        secondResponse.body());

    assertEquals(
        "SUPPLIER_EMAIL_ALREADY_EXISTS",
        body.at("/errors/0/code").asText());

    assertEquals(
        "email",
        body.at("/errors/0/field").asText());
  }

  private HttpResponse<String> postSupplier(
      String name,
      String taxId,
      String email) throws Exception {

    var body = """
        {
          "name": "%s",
          "taxId": "%s",
          "email": "%s"
        }
        """.formatted(name, taxId, email);

    var request = HttpRequest.newBuilder()
        .uri(uri("/suppliers"))
        .header("Content-Type", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(body))
        .build();

    return httpClient.send(
        request,
        HttpResponse.BodyHandlers.ofString());
  }

  private URI uri(String path) {
    return URI.create(
        "http://localhost:%d%s"
            .formatted(app.port(), path));
  }

  private String numericTaxId() {
    var digits = UUID.randomUUID()
        .toString()
        .replaceAll("\\D", "");

    return (digits + "00000000000000")
        .substring(0, 14);
  }
}
