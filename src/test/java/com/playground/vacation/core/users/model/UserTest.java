package com.playground.vacation.core.users.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.playground.vacation.core.users.domain.model.User;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

import java.time.Instant;
import java.util.UUID;
import java.util.Set;

import com.playground.vacation.core.users.domain.model.UserPermission;

public class UserTest {

  @Test
  void shouldCreateActiveUser() {
    var notification = new ValidationNotification();

    var result = User.create("John Doe", "JOHN@EXAMPLE.COM", notification);

    assertTrue(notification.isValid());
    assertTrue(result.isPresent());

    var user = result.orElseThrow();

    assertNotNull(user.id());
    assertEquals("John Doe", user.name());
    assertEquals("john@example.com", user.email());
    assertTrue(user.active());
    assertNotNull(user.createdAt());
  }

  @Test
  void shouldNormalizeNameAndEmail() {
    var notification = new ValidationNotification();

    var result = User.create("  John Doe  ", "  JOHN@EXAMPLE.COM  ", notification);

    assertTrue(notification.isValid());

    var user = result.orElseThrow();

    assertEquals("John Doe", user.name());
    assertEquals("john@example.com", user.email());
  }

  @Test
  void shouldNotCreateUserWhenDataIsInvalid() {
    var notification = new ValidationNotification();

    var result = User.create("", "invalid-email", notification);

    assertTrue(result.isEmpty());
    assertTrue(notification.hasErrors());
    assertEquals(2, notification.errors().size());
  }

  @Test
  void shouldReturnAllValidationErrors() {
    var notification = new ValidationNotification();

    var result = User.create(null, null, notification);

    assertTrue(result.isEmpty());

    var errors = notification.errors();

    assertEquals(2, errors.size());

    assertTrue(
        errors.stream().anyMatch(error -> error.code().equals("USER_NAME_REQUIRED") && error.field().equals("name")));

    assertTrue(
        errors.stream().anyMatch(error -> error.code().equals("USER_EMAIL_REQUIRED") && error.field().equals("email")));
  }

  @Test
  void shouldRejectShortName() {
    var notification = new ValidationNotification();

    var result = User.create("Jo", "john@example.com", notification);

    assertTrue(result.isEmpty());
    assertEquals(1, notification.errors().size());

    var error = notification.errors().getFirst();

    assertEquals("USER_NAME_TOO_SHORT", error.code());
    assertEquals("name", error.field());
    assertEquals("User name must have at least 3 characters", error.message());
  }

  @Test
  void shouldRejectInvalidEmail() {
    var notification = new ValidationNotification();

    var result = User.create("John Doe", "invalid-email", notification);

    assertTrue(result.isEmpty());
    assertEquals(1, notification.errors().size());

    var error = notification.errors().getFirst();

    assertEquals("USER_EMAIL_INVALID", error.code());
    assertEquals("email", error.field());
    assertEquals("User email is invalid", error.message());
  }

  @Test
  void shouldRestoreExistingUser() {
    var id = UUID.randomUUID();
    var createdAt = Instant.parse("2026-07-23T20:00:00Z");

    var user = User.restore(id, "John Doe", "john@example.com", false, createdAt);

    assertEquals(id, user.id());
    assertEquals("John Doe", user.name());
    assertEquals("john@example.com", user.email());
    assertFalse(user.active());
    assertEquals(createdAt, user.createdAt());
  }

  @Test
  void shouldCreateUserWithImmutablePermissions() {
    var notification = new ValidationNotification();

    var user = User.create(
        "John Doe",
        "john@example.com",
        Set.of(UserPermission.USER_READ, UserPermission.INVENTORY_WRITE),
        notification).orElseThrow();

    assertEquals(
        Set.of(UserPermission.USER_READ, UserPermission.INVENTORY_WRITE),
        user.permissions());
    assertThrows(
        UnsupportedOperationException.class,
        () -> user.permissions().add(UserPermission.USER_WRITE));
  }
}
