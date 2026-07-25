package com.playground.vacation.core.inventory.domain.model;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.playground.vacation.shared.domain.validation.ValidationError;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

public final class InventoryMovement {

  private static final int MAX_REASON_LENGTH = 250;

  private final UUID id;
  private final UUID productId;
  private final UUID userId;
  private final InventoryMovementType type;
  private final long quantity;
  private final String reason;
  private final Instant createdAt;

  private InventoryMovement(
      UUID id,
      UUID productId,
      UUID userId,
      InventoryMovementType type,
      long quantity,
      String reason,
      Instant createdAt) {

    this.id = Objects.requireNonNull(id);
    this.productId = Objects.requireNonNull(productId);
    this.userId = Objects.requireNonNull(userId);
    this.type = Objects.requireNonNull(type);
    this.quantity = quantity;
    this.reason = Objects.requireNonNull(reason);
    this.createdAt = Objects.requireNonNull(createdAt);
  }

  public static Optional<InventoryMovement> createEntry(
      UUID productId,
      UUID userId,
      long quantity,
      String reason,
      ValidationNotification notification) {

    Objects.requireNonNull(
        notification,
        "Validation notification is required");

    var normalizedReason = normalizeReason(reason);

    validate(
        productId,
        userId,
        quantity,
        normalizedReason,
        notification);

    if (notification.hasErrors()) {
      return Optional.empty();
    }

    return Optional.of(
        new InventoryMovement(
            UUID.randomUUID(),
            productId,
            userId,
            InventoryMovementType.ENTRY,
            quantity,
            normalizedReason,
            Instant.now().truncatedTo(ChronoUnit.MICROS)));
  }

  public static Optional<InventoryMovement> createExit(
      UUID productId,
      UUID userId,
      long quantity,
      String reason,
      ValidationNotification notification) {
    Objects.requireNonNull(notification, "Validation notification is required");
    var normalizedReason = normalizeReason(reason);
    validate(productId, userId, quantity, normalizedReason, notification);
    if (notification.hasErrors()) {
      return Optional.empty();
    }
    return Optional.of(new InventoryMovement(
        UUID.randomUUID(), productId, userId, InventoryMovementType.EXIT,
        quantity, normalizedReason,
        Instant.now().truncatedTo(ChronoUnit.MICROS)));
  }

  public static InventoryMovement restore(
      UUID id,
      UUID productId,
      UUID userId,
      InventoryMovementType type,
      long quantity,
      String reason,
      Instant createdAt) {

    return new InventoryMovement(
        id,
        productId,
        userId,
        type,
        quantity,
        reason,
        createdAt);
  }

  private static void validate(
      UUID productId,
      UUID userId,
      long quantity,
      String reason,
      ValidationNotification notification) {

    if (productId == null) {
      notification.add(
          ValidationError.field(
              "INVENTORY_PRODUCT_ID_REQUIRED",
              "productId",
              "Inventory product id is required"));
    }

    if (userId == null) {
      notification.add(
          ValidationError.field(
              "INVENTORY_USER_ID_REQUIRED",
              "userId",
              "Inventory user id is required"));
    }

    if (quantity <= 0) {
      notification.add(
          ValidationError.field(
              "INVENTORY_QUANTITY_INVALID",
              "quantity",
              "Inventory quantity must be greater than zero"));
    }

    if (reason.isBlank()) {
      notification.add(
          ValidationError.field(
              "INVENTORY_REASON_REQUIRED",
              "reason",
              "Inventory movement reason is required"));

      return;
    }

    if (reason.length() > MAX_REASON_LENGTH) {
      notification.add(
          ValidationError.field(
              "INVENTORY_REASON_TOO_LONG",
              "reason",
              "Inventory movement reason must have at most 250 characters"));
    }
  }

  private static String normalizeReason(String reason) {
    return reason == null
        ? ""
        : reason.trim().replaceAll("\\s+", " ");
  }

  public UUID id() {
    return id;
  }

  public UUID productId() {
    return productId;
  }

  public UUID userId() {
    return userId;
  }

  public InventoryMovementType type() {
    return type;
  }

  public long quantity() {
    return quantity;
  }

  public String reason() {
    return reason;
  }

  public Instant createdAt() {
    return createdAt;
  }
}
