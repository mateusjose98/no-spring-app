package com.playground.vacation.core.products.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.playground.vacation.core.products.domain.validation.ProductValidator;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

public final class Product {

  private final UUID id;
  private final UUID supplierId;
  private final String sku;
  private final String name;
  private final String description;
  private final BigDecimal price;
  private final boolean active;
  private final Instant createdAt;

  private Product(
      UUID id,
      UUID supplierId,
      String sku,
      String name,
      String description,
      BigDecimal price,
      boolean active,
      Instant createdAt) {

    this.id = Objects.requireNonNull(id);
    this.supplierId = Objects.requireNonNull(supplierId);
    this.sku = Objects.requireNonNull(sku);
    this.name = Objects.requireNonNull(name);
    this.description = Objects.requireNonNull(description);
    this.price = Objects.requireNonNull(price);
    this.active = active;
    this.createdAt = Objects.requireNonNull(createdAt);
  }

  public static Optional<Product> create(
      UUID supplierId,
      String sku,
      String name,
      String description,
      BigDecimal price,
      ValidationNotification notification) {

    Objects.requireNonNull(
        notification,
        "Validation notification is required");

    var normalizedSku = normalizeSku(sku);
    var normalizedName = normalizeText(name);
    var normalizedDescription = normalizeText(description);

    ProductValidator.validateCreation(
        supplierId,
        normalizedSku,
        normalizedName,
        normalizedDescription,
        price,
        notification);

    if (notification.hasErrors()) {
      return Optional.empty();
    }

    return Optional.of(
        new Product(
            UUID.randomUUID(),
            supplierId,
            normalizedSku,
            normalizedName,
            normalizedDescription,
            price.setScale(2),
            true,
            Instant.now().truncatedTo(ChronoUnit.MICROS)));
  }

  public static Product restore(
      UUID id,
      UUID supplierId,
      String sku,
      String name,
      String description,
      BigDecimal price,
      boolean active,
      Instant createdAt) {

    return new Product(
        id,
        supplierId,
        sku,
        name,
        description,
        price,
        active,
        createdAt);
  }

  private static String normalizeSku(String sku) {
    return sku == null
        ? ""
        : sku.trim().toUpperCase();
  }

  private static String normalizeText(String value) {
    return value == null
        ? ""
        : value.trim().replaceAll("\\s+", " ");
  }

  public UUID id() {
    return id;
  }

  public UUID supplierId() {
    return supplierId;
  }

  public String sku() {
    return sku;
  }

  public String name() {
    return name;
  }

  public String description() {
    return description;
  }

  public BigDecimal price() {
    return price;
  }

  public boolean active() {
    return active;
  }

  public Instant createdAt() {
    return createdAt;
  }
}