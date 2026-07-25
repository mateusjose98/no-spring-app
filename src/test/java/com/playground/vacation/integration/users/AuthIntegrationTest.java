package com.playground.vacation.integration.users;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.playground.vacation.bootstrap.AdminBootstrapper;
import com.playground.vacation.bootstrap.ApplicationProperties;
import com.playground.vacation.bootstrap.DatabaseFactory;
import com.playground.vacation.bootstrap.DatabaseFactory.DatabaseComponents;
import com.playground.vacation.bootstrap.SecurityFilter;
import com.playground.vacation.core.users.adapter.in.AuthController;
import com.playground.vacation.core.users.adapter.in.AuthRoutes;
import com.playground.vacation.core.users.adapter.out.JdbiUserRepository;
import com.playground.vacation.core.users.adapter.out.JdbiUserSessionRepository;
import com.playground.vacation.core.users.application.service.CreateUserService;
import com.playground.vacation.core.users.application.service.LoginService;
import com.playground.vacation.core.users.application.service.LogoutService;
import com.playground.vacation.core.users.application.service.RefreshTokenService;
import com.playground.vacation.shared.adapter.in.http.GlobalExceptionHandler;
import com.playground.vacation.shared.security.Argon2PasswordHasher;
import com.playground.vacation.shared.security.JwtKeyProvider;
import com.playground.vacation.shared.security.JwtTokenService;
import com.playground.vacation.shared.security.LoginAttemptTracker;
import com.playground.vacation.shared.security.RevokedTokenCache;

import io.javalin.Javalin;

public class AuthIntegrationTest {

  private static final String ADMIN_EMAIL = "admin@test.local";
  private static final String ADMIN_PASSWORD = "test-bootstrap-password";

  private DatabaseComponents database;
  private Javalin app;
  private HttpClient httpClient;
  private ObjectMapper objectMapper;
  private RevokedTokenCache revokedTokenCache;

  @BeforeEach
  void setUp() {
    var properties = ApplicationProperties.load();
    database = DatabaseFactory.create(properties);

    var userRepository = new JdbiUserRepository(database.jdbi());
    var sessionRepository = new JdbiUserSessionRepository(database.jdbi());
    var passwordHasher = new Argon2PasswordHasher();
    revokedTokenCache = new RevokedTokenCache();

    var keyProvider = JwtKeyProvider.generate();
    var jwtService = new JwtTokenService(
        keyProvider,
        properties.getRequired("security.jwt.issuer"),
        properties.getRequired("security.jwt.audience"),
        properties.getLong("security.jwt.access-token-seconds", 60L),
        Clock.systemUTC());

    var attemptTracker = new LoginAttemptTracker(5, Duration.ofMinutes(5));
    long refreshDays = 7L;

    var loginService = new LoginService(
        userRepository, sessionRepository, passwordHasher,
        jwtService, attemptTracker, refreshDays);

    var refreshService = new RefreshTokenService(
        userRepository, sessionRepository, jwtService, refreshDays);

    var logoutService = new LogoutService(sessionRepository);
    var createUserService = new CreateUserService(userRepository, passwordHasher);

    var securityFilter = new SecurityFilter(
        jwtService, sessionRepository, userRepository, revokedTokenCache);

    var authController = new AuthController(
        loginService, refreshService, logoutService, logoutService,
        revokedTokenCache, refreshDays, false);

    app = Javalin.create(config -> {
      config.jsonMapper(new io.javalin.json.JavalinJackson()
          .updateMapper(m -> m.registerModule(new JavaTimeModule())));
      config.routes.before(securityFilter::apply);
      GlobalExceptionHandler.register(config.routes);
      AuthRoutes.register(config.routes, authController);
    });
    app.start(0);

    // Provision admin for tests
    AdminBootstrapper.provision(properties, userRepository, createUserService);

    httpClient = HttpClient.newBuilder()
        .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
        .build();
    objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
  }

  @AfterEach
  void tearDown() {
    if (app != null)
      app.stop();
    if (database != null)
      database.close();
  }

  // --- Login ---

  @Test
  void shouldLoginSuccessfullyAndReturnTokens() throws Exception {
    var response = login(ADMIN_EMAIL, ADMIN_PASSWORD);

    assertEquals(200, response.statusCode());
    var body = objectMapper.readTree(response.body());
    assertTrue(body.at("/success").asBoolean());
    assertFalse(body.at("/data/accessToken").asText().isBlank());
    assertEquals("Bearer", body.at("/data/tokenType").asText());
    assertTrue(body.at("/data/expiresIn").asLong() > 0);
  }

  @Test
  void shouldReturnUnauthorizedForWrongPassword() throws Exception {
    var response = login(ADMIN_EMAIL, "wrong-password");

    assertEquals(401, response.statusCode());
    var body = objectMapper.readTree(response.body());
    assertFalse(body.at("/success").asBoolean());
    assertEquals("INVALID_CREDENTIALS", body.at("/errors/0/code").asText());
  }

  @Test
  void shouldReturnUnauthorizedForUnknownEmail() throws Exception {
    var response = login("nobody@example.com", "anything");

    assertEquals(401, response.statusCode());
    assertEquals("INVALID_CREDENTIALS",
        objectMapper.readTree(response.body()).at("/errors/0/code").asText());
  }

  // --- Protected routes ---

  @Test
  void shouldRejectProtectedRouteWithoutToken() throws Exception {
    var response = get("/auth/logout");
    assertEquals(401, response.statusCode());
    assertEquals("MISSING_TOKEN",
        objectMapper.readTree(response.body()).at("/errors/0/code").asText());
  }

  @Test
  void shouldRejectProtectedRouteWithInvalidToken() throws Exception {
    var response = postWithBearer("/auth/logout", "invalid.token.here");
    assertEquals(401, response.statusCode());
    assertEquals("INVALID_TOKEN",
        objectMapper.readTree(response.body()).at("/errors/0/code").asText());
  }

  // --- Logout ---

  @Test
  void shouldLogoutAndInvalidateToken() throws Exception {
    var loginBody = objectMapper.readTree(
        login(ADMIN_EMAIL, ADMIN_PASSWORD).body());
    var accessToken = loginBody.at("/data/accessToken").asText();

    var logoutResponse = postWithBearer("/auth/logout", accessToken);
    assertEquals(200, logoutResponse.statusCode());

    // After logout, the same token should be rejected.
    var secondRequest = postWithBearer("/auth/logout", accessToken);
    assertEquals(401, secondRequest.statusCode());
  }

  // --- Refresh ---

  @Test
  void shouldRefreshAndReturnNewAccessToken() throws Exception {
    var loginResponse = login(ADMIN_EMAIL, ADMIN_PASSWORD);
    var firstToken = objectMapper.readTree(loginResponse.body())
        .at("/data/accessToken").asText();

    var refreshResponse = postEmpty("/auth/refresh");

    assertEquals(200, refreshResponse.statusCode());
    var body = objectMapper.readTree(refreshResponse.body());
    assertTrue(body.at("/success").asBoolean());
    var newToken = body.at("/data/accessToken").asText();
    assertFalse(newToken.isBlank());
    // New token is different from the first
    assertFalse(newToken.equals(firstToken));
  }

  @Test
  void shouldReturn401OnRefreshWithoutCookie() throws Exception {
    // Fresh client without cookies
    var freshClient = HttpClient.newHttpClient();
    var request = HttpRequest.newBuilder()
        .uri(URI.create("http://localhost:%d/auth/refresh".formatted(app.port())))
        .POST(HttpRequest.BodyPublishers.noBody())
        .build();
    var response = freshClient.send(request, HttpResponse.BodyHandlers.ofString());
    assertEquals(401, response.statusCode());
  }

  // --- Helpers ---

  private HttpResponse<String> login(String email, String password) throws Exception {
    var body = """
        { "email": "%s", "password": "%s" }
        """.formatted(email, password);
    return post("/auth/login", body);
  }

  private HttpResponse<String> post(String path, String body) throws Exception {
    var request = HttpRequest.newBuilder()
        .uri(URI.create("http://localhost:%d%s".formatted(app.port(), path)))
        .header("Content-Type", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(body))
        .build();
    return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
  }

  private HttpResponse<String> postEmpty(String path) throws Exception {
    var request = HttpRequest.newBuilder()
        .uri(URI.create("http://localhost:%d%s".formatted(app.port(), path)))
        .POST(HttpRequest.BodyPublishers.noBody())
        .build();
    return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
  }

  private HttpResponse<String> postWithBearer(String path, String token) throws Exception {
    var request = HttpRequest.newBuilder()
        .uri(URI.create("http://localhost:%d%s".formatted(app.port(), path)))
        .header("Authorization", "Bearer " + token)
        .POST(HttpRequest.BodyPublishers.noBody())
        .build();
    return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
  }

  private HttpResponse<String> get(String path) throws Exception {
    var request = HttpRequest.newBuilder()
        .uri(URI.create("http://localhost:%d%s".formatted(app.port(), path)))
        .GET()
        .build();
    return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
  }
}
