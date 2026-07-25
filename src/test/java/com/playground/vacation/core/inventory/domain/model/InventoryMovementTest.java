package com.playground.vacation.core.inventory.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.playground.vacation.shared.domain.validation.ValidationNotification;

class InventoryMovementTest {

  @Test
  void shouldCreateEntryWithUser() {
    var notification = new ValidationNotification();
    var productId = UUID.randomUUID();
    var userId = UUID.randomUUID();

    var movement = InventoryMovement.createEntry(
        productId,
        userId,
        10,
        "  Initial   stock  ",
        notification)
        .orElseThrow();

    assertFalse(notification.hasErrors());
    assertEquals(productId, movement.productId());
    assertEquals(userId, movement.userId());
    assertEquals(InventoryMovementType.ENTRY, movement.type());
    assertEquals(10, movement.quantity());
    assertEquals("Initial stock", movement.reason());
  }

  @Test
  void shouldRequireUserWhenCreatingEntry() {
    var notification = new ValidationNotification();

    var movement = InventoryMovement.createEntry(
        UUID.randomUUID(),
        null,
        10,
        "Initial stock",
        notification);

    assertTrue(movement.isEmpty());
    assertEquals(1, notification.errors().size());
    assertEquals(
        "INVENTORY_USER_ID_REQUIRED",
        notification.errors().getFirst().code());
    assertEquals(
        "userId",
        notification.errors().getFirst().field());
  }
}
