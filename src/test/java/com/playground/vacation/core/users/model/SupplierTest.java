package com.playground.vacation.core.users.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.playground.vacation.core.supplier.domain.model.Supplier;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

class SupplierTest {

  @Test
  void shouldCreateSupplier() {
    var notification = new ValidationNotification();

    var supplier = Supplier.create(
        "Acme Supplies",
        "12345678000195",
        "contact@acme.com",
        notification)
        .orElseThrow();

    assertFalse(notification.hasErrors());

    assertNotNull(supplier.id());
    assertEquals("Acme Supplies", supplier.name());
    assertEquals("12345678000195", supplier.taxId());
    assertEquals("contact@acme.com", supplier.email());
    assertTrue(supplier.active());
    assertNotNull(supplier.createdAt());
  }

  @Test
  void shouldNormalizeSupplierData() {
    var notification = new ValidationNotification();

    var supplier = Supplier.create(
        "  Acme   Supplies  ",
        "12.345.678/0001-95",
        "  CONTACT@ACME.COM  ",
        notification)
        .orElseThrow();

    assertFalse(notification.hasErrors());

    assertEquals(
        "Acme Supplies",
        supplier.name());

    assertEquals(
        "12345678000195",
        supplier.taxId());

    assertEquals(
        "contact@acme.com",
        supplier.email());
  }

  @Test
  void shouldAccumulateValidationErrors() {
    var notification = new ValidationNotification();

    var supplier = Supplier.create(
        "",
        "123",
        "invalid-email",
        notification);

    assertTrue(supplier.isEmpty());
    assertTrue(notification.hasErrors());
    assertEquals(3, notification.errors().size());

    assertEquals(
        "SUPPLIER_NAME_REQUIRED",
        notification.errors().get(0).code());

    assertEquals(
        "SUPPLIER_TAX_ID_INVALID",
        notification.errors().get(1).code());

    assertEquals(
        "SUPPLIER_EMAIL_INVALID",
        notification.errors().get(2).code());
  }

  @Test
  void shouldRestoreSupplier() {
    var id = UUID.randomUUID();
    var createdAt = Instant.parse(
        "2026-07-24T12:00:00Z");

    var supplier = Supplier.restore(
        id,
        "Acme Supplies",
        "12345678000195",
        "contact@acme.com",
        false,
        createdAt);

    assertEquals(id, supplier.id());
    assertEquals("Acme Supplies", supplier.name());
    assertEquals("12345678000195", supplier.taxId());
    assertEquals("contact@acme.com", supplier.email());
    assertFalse(supplier.active());
    assertEquals(createdAt, supplier.createdAt());
  }

  @Test
  void shouldReturnErrorsForRequiredFields() {
    var notification = new ValidationNotification();

    var supplier = Supplier.create(
        null,
        null,
        null,
        notification);

    assertTrue(supplier.isEmpty());
    assertEquals(3, notification.errors().size());

    assertEquals(
        "SUPPLIER_NAME_REQUIRED",
        notification.errors().get(0).code());

    assertEquals(
        "SUPPLIER_TAX_ID_REQUIRED",
        notification.errors().get(1).code());

    assertEquals(
        "SUPPLIER_EMAIL_REQUIRED",
        notification.errors().get(2).code());
  }
}