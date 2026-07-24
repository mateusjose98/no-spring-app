package com.playground.vacation.core.product.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.playground.vacation.core.products.domain.model.Product;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

class ProductTest {

  @Test
  void shouldCreateProduct() {
    var notification = new ValidationNotification();
    var supplierId = UUID.randomUUID();

    var product = Product.create(
        supplierId,
        "NOTEBOOK-001",
        "Notebook Pro",
        "Business notebook",
        new BigDecimal("3999.90"),
        notification)
        .orElseThrow();

    assertFalse(notification.hasErrors());

    assertEquals(supplierId, product.supplierId());
    assertEquals("NOTEBOOK-001", product.sku());
    assertEquals("Notebook Pro", product.name());
    assertEquals("Business notebook", product.description());
    assertEquals(
        new BigDecimal("3999.90"),
        product.price());

    assertTrue(product.active());
  }

  @Test
  void shouldNormalizeProductData() {
    var notification = new ValidationNotification();

    var product = Product.create(
        UUID.randomUUID(),
        "  notebook-001  ",
        "  Notebook   Pro  ",
        "  Business   notebook  ",
        new BigDecimal("3999.9"),
        notification)
        .orElseThrow();

    assertEquals("NOTEBOOK-001", product.sku());
    assertEquals("Notebook Pro", product.name());
    assertEquals(
        "Business notebook",
        product.description());

    assertEquals(
        new BigDecimal("3999.90"),
        product.price());
  }

  @Test
  void shouldAccumulateValidationErrors() {
    var notification = new ValidationNotification();

    var product = Product.create(
        null,
        "",
        "",
        "",
        new BigDecimal("-1.001"),
        notification);

    assertTrue(product.isEmpty());
    assertEquals(5, notification.errors().size());

    assertEquals(
        "PRODUCT_SUPPLIER_ID_REQUIRED",
        notification.errors().get(0).code());

    assertEquals(
        "PRODUCT_SKU_REQUIRED",
        notification.errors().get(1).code());

    assertEquals(
        "PRODUCT_NAME_REQUIRED",
        notification.errors().get(2).code());

    assertEquals(
        "PRODUCT_PRICE_INVALID",
        notification.errors().get(3).code());

    assertEquals(
        "PRODUCT_PRICE_SCALE_INVALID",
        notification.errors().get(4).code());
  }
}