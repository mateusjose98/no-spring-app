package com.playground.vacation.integration.users;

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
import com.playground.vacation.core.users.adapter.in.UserController;
import com.playground.vacation.core.users.adapter.in.UserRoutes;
import com.playground.vacation.core.users.adapter.out.JdbiUserRepository;
import com.playground.vacation.core.users.application.service.CreateUserService;
import com.playground.vacation.core.users.application.service.GetUserByIdService;
import com.playground.vacation.shared.security.Argon2PasswordHasher;

import io.javalin.Javalin;

class GetUserByIdHttpIntegrationTest {

  private DatabaseComponents database;
  private Javalin app;
  private HttpClient httpClient;
  private ObjectMapper objectMapper;

  @BeforeEach
  void setUp() {
    database = DatabaseFactory.create(ApplicationProperties.load());
    var repository = new JdbiUserRepository(database.jdbi());
    app = Javalin.create(config -> {
      config.routes.before(ctx -> com.playground.vacation.shared.adapter.in.http.RequestActor.set(
          ctx, com.playground.vacation.shared.application.security.SystemActor.BOOTSTRAP));
      UserRoutes.register(config.routes, new UserController(
            new CreateUserService(repository, new Argon2PasswordHasher()),
            new GetUserByIdService(repository)));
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
  void shouldFindPersistedUserById() throws Exception {
    var email = "get-%s@example.com".formatted(UUID.randomUUID());
    var createResponse = post("""
        { "name": "John Doe", "email": "%s", "password": "ValidPass1!" }
        """.formatted(email));
    assertEquals(201, createResponse.statusCode());
    var id = objectMapper.readTree(createResponse.body()).at("/data/id").asText();

    var response = get("/users/" + id);

    assertEquals(200, response.statusCode());
    JsonNode body = objectMapper.readTree(response.body());
    assertTrue(body.at("/success").asBoolean());
    assertEquals(id, body.at("/data/id").asText());
    assertEquals(email, body.at("/data/email").asText());
  }

  @Test
  void shouldReturnNotFoundForUnknownId() throws Exception {
    var response = get("/users/" + UUID.randomUUID());

    assertEquals(404, response.statusCode());
    assertFalse(objectMapper.readTree(response.body()).at("/success").asBoolean());
    assertEquals("USER_NOT_FOUND", objectMapper.readTree(response.body()).at("/errors/0/code").asText());
  }

  @Test
  void shouldReturnBadRequestForMalformedId() throws Exception {
    var response = get("/users/not-a-uuid");

    assertEquals(400, response.statusCode());
    assertEquals("USER_ID_INVALID", objectMapper.readTree(response.body()).at("/errors/0/code").asText());
  }

  private HttpResponse<String> post(String body) throws Exception {
    return httpClient.send(HttpRequest.newBuilder().uri(uri("/users")).header("Content-Type", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
  }

  private HttpResponse<String> get(String path) throws Exception {
    return httpClient.send(HttpRequest.newBuilder().uri(uri(path)).GET().build(), HttpResponse.BodyHandlers.ofString());
  }

  private URI uri(String path) {
    return URI.create("http://localhost:%d%s".formatted(app.port(), path));
  }
}
