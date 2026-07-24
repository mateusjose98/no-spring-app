package com.playground.vacation.core.users.adapter.in;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.playground.vacation.core.users.application.port.in.CreateUserOutput;
import com.playground.vacation.core.users.application.port.in.CreateUserUseCase;
import com.playground.vacation.core.users.domain.model.User;
import com.playground.vacation.shared.application.result.UseCaseResult;
import com.playground.vacation.shared.domain.validation.ValidationError;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

import io.javalin.Javalin;

@ExtendWith(MockitoExtension.class)
class CreateUserHttpTest {

  @Mock
  private CreateUserUseCase createUserUseCase;
  private Javalin app;
  private HttpClient httpClient;
  private ObjectMapper objectMapper;

  @BeforeEach
  void setUp() {
    var controller = new UserController(createUserUseCase);

    app = Javalin.create(config -> UserRoutes.register(
        config.routes,
        controller));

    app.start(0);

    httpClient = HttpClient.newHttpClient();
    objectMapper = new ObjectMapper();
  }

  @AfterEach
  void tearDown() {
    if (app != null) {
      app.stop();
    }
  }

  @Test
  void shouldCreateUser() throws Exception {
    var notification = new ValidationNotification();
    var output = CreateUserOutput.from(User.create(
        "José Mateus",
        "jose.mateus@example.com",
        notification)
        .orElseThrow());

    when(createUserUseCase.execute(any()))
        .thenReturn(UseCaseResult.success(output));

    var response = postUser(
        "José Mateus",
        "jose.mateus@example.com");

    assertEquals(201, response.statusCode());

    JsonNode body = objectMapper.readTree(response.body());

    assertTrue(body.get("success").asBoolean());
    assertNotNull(body.get("data"));
    assertFalse(body.get("data").isNull());
    assertTrue(body.get("errors").isArray());
    assertTrue(body.get("errors").isEmpty());

    assertEquals(
        "José Mateus",
        body.at("/data/name").asText());

    assertEquals(
        "jose.mateus@example.com",
        body.at("/data/email").asText());

    assertTrue(body.at("/data/active").asBoolean());
    assertFalse(body.at("/data/id").asText().isBlank());
  }

  @Test
  void shouldReturnValidationErrorWhenUserDataIsInvalid()
      throws Exception {

    when(createUserUseCase.execute(any()))
        .thenReturn(
            UseCaseResult.validationFailure(
                List.of(
                    ValidationError.field(
                        "USER_NAME_REQUIRED",
                        "name",
                        "User name is required"),
                    ValidationError.field(
                        "USER_EMAIL_INVALID",
                        "email",
                        "User email is invalid"))));

    var response = postUser(
        "",
        "invalid-email");

    assertEquals(422, response.statusCode());

    JsonNode body = objectMapper.readTree(response.body());

    assertFalse(body.get("success").asBoolean());
    assertTrue(body.get("data").isNull());

    assertTrue(body.get("errors").isArray());
    assertEquals(2, body.get("errors").size());

    assertEquals(
        "USER_NAME_REQUIRED",
        body.at("/errors/0/code").asText());

    assertEquals(
        "name",
        body.at("/errors/0/field").asText());

    assertEquals(
        "USER_EMAIL_INVALID",
        body.at("/errors/1/code").asText());

    assertEquals(
        "email",
        body.at("/errors/1/field").asText());
  }

  @Test
  void shouldReturnConflictWhenEmailAlreadyExists()
      throws Exception {

    when(createUserUseCase.execute(any()))
        .thenReturn(
            UseCaseResult.conflict(
                ValidationError.field(
                    "USER_EMAIL_ALREADY_EXISTS",
                    "email",
                    "A user with this email already exists")));

    var request = HttpRequest.newBuilder()
        .uri(URI.create(
            "http://localhost:%d/users".formatted(app.port())))
        .header("Content-Type", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString("""
            {
              "name": "José Mateus",
              "email": "jose.mateus@example.com"
            }
            """))
        .build();

    var response = httpClient.send(
        request,
        HttpResponse.BodyHandlers.ofString());

    assertEquals(409, response.statusCode());

    JsonNode body = objectMapper.readTree(response.body());

    assertFalse(body.get("success").asBoolean());
    assertTrue(body.get("data").isNull());

    assertTrue(body.get("errors").isArray());
    assertEquals(1, body.get("errors").size());

    assertEquals(
        "USER_EMAIL_ALREADY_EXISTS",
        body.at("/errors/0/code").asText());

    assertEquals(
        "email",
        body.at("/errors/0/field").asText());

    assertEquals(
        "A user with this email already exists",
        body.at("/errors/0/message").asText());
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
            "http://localhost:%d/users".formatted(app.port())))
        .header("Content-Type", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(body))
        .build();

    return httpClient.send(
        request,
        HttpResponse.BodyHandlers.ofString());
  }
}