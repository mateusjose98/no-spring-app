package com.playground.vacation.core.users.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.playground.vacation.core.users.domain.model.User;

import java.time.Instant;
import java.util.UUID;



public class UserTest {

  @Test
  void shouldCreateAnActiveUser() {
    var user = User.create(
        "John Doe",
        "JOHN@EXAMPLE.COM");

    assertNotNull(user.id());
    assertEquals("John Doe", user.name());
    assertEquals("john@example.com", user.email());
    assertTrue(user.active());
    assertNotNull(user.createdAt());
  }

  @Test
  void shouldTrimUserName() {
    var user = User.create(
        "  John Doe  ",
        "john@example.com");

    assertEquals("John Doe", user.name());
  }

  @Test
  void shouldNormalizeEmail() {
    var user = User.create(
        "John Doe",
        "  JOHN@EXAMPLE.COM  ");

    assertEquals("john@example.com", user.email());
  }

  @Test
  void shouldRejectNullName() {
    assertThrows(
        IllegalArgumentException.class,
        () -> User.create(
            null,
            "john@example.com"));
  }

  @Test
  void shouldRejectShortName() {
    var exception = assertThrows(
        IllegalArgumentException.class,
        () -> User.create(
            "Jo",
            "john@example.com"));

    assertEquals(
        "User name must have at least 3 characters",
        exception.getMessage());
  }

  @Test
  void shouldRejectInvalidEmail() {
    var exception = assertThrows(
        IllegalArgumentException.class,
        () -> User.create(
            "John Doe",
            "invalid-email"));

    assertEquals(
        "User email is invalid",
        exception.getMessage());
  }

  @Test
  void shouldDeactivateUser() {
    var user = User.create(
        "John Doe",
        "john@example.com");

    var inactiveUser = user.deactivate();

    assertFalse(inactiveUser.active());
    assertTrue(user.active());
    assertEquals(user.id(), inactiveUser.id());
    assertEquals(user.createdAt(), inactiveUser.createdAt());
  }

  @Test
  void shouldRestoreExistingUser() {
    var id = UUID.randomUUID();
    var createdAt = Instant.parse("2026-07-23T20:00:00Z");

    var user = User.restore(
        id,
        "John Doe",
        "john@example.com",
        false,
        createdAt);

    assertEquals(id, user.id());
    assertEquals("John Doe", user.name());
    assertEquals("john@example.com", user.email());
    assertFalse(user.active());
    assertEquals(createdAt, user.createdAt());
  }
}
