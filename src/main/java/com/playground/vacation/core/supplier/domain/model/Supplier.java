package com.playground.vacation.core.supplier.domain.model;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.playground.vacation.core.supplier.domain.validation.SupplierValidator;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

public final class Supplier {

  private final UUID id;
  private final String name;
  private final String taxId;
  private final String email;
  private final boolean active;
  private final Instant createdAt;

  private Supplier(
      UUID id,
      String name,
      String taxId,
      String email,
      boolean active,
      Instant createdAt) {

    this.id = Objects.requireNonNull(id);
    this.name = name;
    this.taxId = taxId;
    this.email = email;
    this.active = active;
    this.createdAt = Objects.requireNonNull(createdAt);
  }

  public static Optional<Supplier> create(
      String name,
      String taxId,
      String email,
      ValidationNotification notification) {

    Objects.requireNonNull(
        notification,
        "Validation notification is required");

    var normalizedName = normalizeName(name);
    var normalizedTaxId = normalizeTaxId(taxId);
    var normalizedEmail = normalizeEmail(email);

    SupplierValidator.validateCreation(
        normalizedName,
        normalizedTaxId,
        normalizedEmail,
        notification);

    if (notification.hasErrors()) {
      return Optional.empty();
    }

    return Optional.of(
        new Supplier(
            UUID.randomUUID(),
            normalizedName,
            normalizedTaxId,
            normalizedEmail,
            true,
            Instant.now().truncatedTo(ChronoUnit.MICROS)));
  }

  public static Supplier restore(
      UUID id,
      String name,
      String taxId,
      String email,
      boolean active,
      Instant createdAt) {

    return new Supplier(
        id,
        name,
        taxId,
        email,
        active,
        createdAt);
  }

  public Supplier deactivate() {
    return new Supplier(id, name, taxId, email, false, createdAt);
  }

  public static String normalizeTaxIdForLookup(String taxId) {
    return normalizeTaxId(taxId);
  }

  private static String normalizeName(String name) {
    return name == null
        ? ""
        : name.trim().replaceAll("\\s+", " ");
  }

  private static String normalizeTaxId(String taxId) {
    return taxId == null
        ? ""
        : taxId.replaceAll("\\D", "");
  }

  private static String normalizeEmail(String email) {
    return email == null
        ? ""
        : email.trim().toLowerCase();
  }

  public UUID id() {
    return id;
  }

  public String name() {
    return name;
  }

  public String taxId() {
    return taxId;
  }

  public String email() {
    return email;
  }

  public boolean active() {
    return active;
  }

  public Instant createdAt() {
    return createdAt;
  }
}
