package com.playground.vacation.integration.users;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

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
import com.playground.vacation.core.users.domain.model.UserPermission;
import com.playground.vacation.shared.security.Argon2PasswordHasher;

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
                                userRepository, new Argon2PasswordHasher());

                var userController = new UserController(
                                createUserService, Mockito.mock(GetUserByIdService.class));

                app = Javalin.create(config -> {
                        config.routes.before(ctx -> com.playground.vacation.shared.adapter.in.http.RequestActor.set(
                                        ctx, com.playground.vacation.shared.application.security.SystemActor.BOOTSTRAP));
                        UserRoutes.register(config.routes, userController);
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
        void shouldReturnConflictWhenEmailAlreadyExists()
                        throws Exception {

                var email = "duplicate-%s@example.com"
                                .formatted(UUID.randomUUID());

                var firstResponse = postUser(
                                "First User",
                                email);

                assertEquals(201, firstResponse.statusCode());

                var secondResponse = postUser(
                                "Second User",
                                email);

                assertEquals(409, secondResponse.statusCode());

                JsonNode body = objectMapper.readTree(
                                secondResponse.body());

                assertFalse(body.get("success").asBoolean());
                assertTrue(body.get("data").isNull());

                assertEquals(
                                1,
                                body.get("errors").size());

                assertEquals(
                                "USER_EMAIL_ALREADY_EXISTS",
                                body.at("/errors/0/code").asText());

                assertEquals(
                                "email",
                                body.at("/errors/0/field").asText());

                var persistedUser = userRepository
                                .findByEmail(email)
                                .orElseThrow();

                assertEquals(
                                "First User",
                                persistedUser.name());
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

        @Test
        void shouldReturnValidationErrorWhenUserDataIsInvalid()
                        throws Exception {

                var response = postUser(
                                "",
                                "invalid-email");

                assertEquals(422, response.statusCode());

                JsonNode body = objectMapper.readTree(
                                response.body());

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
        void shouldCreateAndPersistUserPermissions()
                        throws Exception {

                var email = "permissions-%s@example.com"
                                .formatted(UUID.randomUUID());

                var response = postUserWithPermissions(
                                "Permissioned User",
                                email,
                                Set.of(
                                                UserPermission.USER_READ,
                                                UserPermission.INVENTORY_WRITE));

                assertEquals(201, response.statusCode());

                JsonNode body = objectMapper.readTree(response.body());

                assertEquals(2, body.at("/data/permissions").size());
                assertTrue(body.at("/data/permissions").toString().contains("USER_READ"));
                assertTrue(body.at("/data/permissions").toString().contains("INVENTORY_WRITE"));

                var persistedUser = userRepository.findByEmail(email).orElseThrow();

                assertEquals(
                                Set.of(
                                                UserPermission.USER_READ,
                                                UserPermission.INVENTORY_WRITE),
                                persistedUser.permissions());
        }

        private HttpResponse<String> postUser(
                        String name,
                        String email) throws Exception {

                var body = """
                                {
                                  "name": "%s",
                                  "email": "%s",
                                  "password": "ValidPass1!"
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

        private HttpResponse<String> postUserWithPermissions(
                        String name,
                        String email,
                        Set<UserPermission> permissions) throws Exception {

                var body = """
                                {
                                  "name": "%s",
                                  "email": "%s",
                                  "password": "ValidPass1!",
                                  "permissions": %s
                                }
                                """.formatted(
                                name,
                                email,
                                objectMapper.writeValueAsString(permissions));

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
