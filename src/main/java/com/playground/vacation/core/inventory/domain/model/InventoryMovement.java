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
  private final String actorId;
  private final InventoryMovementType type;
  private final long quantity;
  private final String reason;
  private final Instant createdAt;

  private InventoryMovement(
      UUID id,
      UUID productId,
      UUID userId,
      String actorId,
      InventoryMovementType type,
      long quantity,
      String reason,
      Instant createdAt) {

    this.id = Objects.requireNonNull(id);
    this.productId = Objects.requireNonNull(productId);
    this.userId = userId;
    this.actorId = Objects.requireNonNull(actorId, "Actor id is required");
    this.type = Objects.requireNonNull(type);
    this.quantity = quantity;
    this.reason = Objects.requireNonNull(reason);
    this.createdAt = Objects.requireNonNull(createdAt);
  }

  public static Optional<InventoryMovement> createEntry(
      UUID productId,
      UUID userId,
      String actorId,
      long quantity,
      String reason,
      ValidationNotification notification) {

    Objects.requireNonNull(
        notification,
        "Validation notification is required");

    var normalizedReason = normalizeReason(reason);

    validate(
        productId,
        actorId,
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
            actorId,
            InventoryMovementType.ENTRY,
            quantity,
            normalizedReason,
            Instant.now().truncatedTo(ChronoUnit.MICROS)));
  }

  public static Optional<InventoryMovement> createEntry(
      UUID productId, UUID userId, long quantity, String reason, ValidationNotification notification) {
    return createEntry(productId, userId, userId == null ? "" : "user:" + userId, quantity, reason, notification);
  }

  public static Optional<InventoryMovement> createExit(
      UUID productId,
      UUID userId,
      String actorId,
      long quantity,
      String reason,
      ValidationNotification notification) {
    Objects.requireNonNull(notification, "Validation notification is required");
    var normalizedReason = normalizeReason(reason);
    validate(productId, actorId, quantity, normalizedReason, notification);
    if (notification.hasErrors()) {
      return Optional.empty();
    }
    return Optional.of(new InventoryMovement(
        UUID.randomUUID(), productId, userId, actorId, InventoryMovementType.EXIT,
        quantity, normalizedReason,
        Instant.now().truncatedTo(ChronoUnit.MICROS)));
  }

  public static Optional<InventoryMovement> createExit(
      UUID productId, UUID userId, long quantity, String reason, ValidationNotification notification) {
    return createExit(productId, userId, userId == null ? "" : "user:" + userId, quantity, reason, notification);
  }

  public static InventoryMovement restore(
      UUID id,
      UUID productId,
      UUID userId,
      String actorId,
      InventoryMovementType type,
      long quantity,
      String reason,
      Instant createdAt) {

    return new InventoryMovement(
        id,
        productId,
        userId,
        actorId,
        type,
        quantity,
        reason,
        createdAt);
  }

  private static void validate(
      UUID productId,
      String actorId,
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

    if (actorId == null || actorId.isBlank()) {
      notification.add(
          ValidationError.field(
              "INVENTORY_ACTOR_REQUIRED",
              "actorId",
              "Inventory actor is required"));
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

  public String actorId() { return actorId; }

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
