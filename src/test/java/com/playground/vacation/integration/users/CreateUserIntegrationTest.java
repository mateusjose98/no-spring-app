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

import io.javalin.Javalin;

public class CreateUserIntegrationTest {

  private DatabaseComponents database;
  private JdbiUserRepository userRepository;
  private Javalin app;
  private HttpClient httpClient;
  private ObjectMapper objectMapper;

  @BeforeEach
  void setUp() {
    var properties = ApplicationProperties.load();
    database = DatabaseFactory.create(properties);

    userRepository = new JdbiUserRepository(
        database.jdbi());

    var createUserService = new CreateUserService(
        userRepository);

    var userController = new UserController(
        createUserService);

    app = Javalin.create(config -> UserRoutes.register(
        config.routes,
        userController));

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
  void shouldCreateAndPersistUser() throws Exception {
    var email = "integration-%s@example.com"
        .formatted(UUID.randomUUID());

    var response = postUser(
        "José Mateus",
        email);

    assertEquals(201, response.statusCode());

    JsonNode body = objectMapper.readTree(
        response.body());

    assertTrue(body.get("success").asBoolean());
    assertTrue(body.get("errors").isArray());
    assertTrue(body.get("errors").isEmpty());

    assertEquals(
        "José Mateus",
        body.at("/data/name").asText());

    assertEquals(
        email,
        body.at("/data/email").asText());

    assertTrue(
        body.at("/data/active").asBoolean());

    var id = body.at("/data/id").asText();

    assertFalse(id.isBlank());

    var persistedUser = userRepository.findByEmail(email);

    assertTrue(persistedUser.isPresent());

    assertEquals(
        UUID.fromString(id),
        persistedUser.orElseThrow().id());

    assertEquals(
        "José Mateus",
        persistedUser.orElseThrow().name());

    assertEquals(
        email,
        persistedUser.orElseThrow().email());

    assertTrue(
        persistedUser.orElseThrow().active());
  }

  private HttpResponse<String> postUser(
      String name,
      String email) throws Exception {

    var body = """
        {
          "name": "%s",
          "email": "%s"
        }
        """.formatted(name, email);

    var request = HttpRequest.newBuilder()
        .uri(URI.create(
            "http://localhost:%d/users"
                .formatted(app.port())))
        .header("Content-Type", "application/json")
        .POST(
            HttpRequest.BodyPublishers.ofString(body))
        .build();

    return httpClient.send(
        request,
        HttpResponse.BodyHandlers.ofString());
  }
}
