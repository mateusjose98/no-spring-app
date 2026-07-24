package com.playground.vacation.core.products.domain.validation;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.regex.Pattern;

import com.playground.vacation.shared.domain.validation.ValidationError;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

public final class ProductValidator {

  private static final int MAX_SKU_LENGTH = 50;
  private static final int MAX_NAME_LENGTH = 150;
  private static final int MAX_DESCRIPTION_LENGTH = 500;

  private static final Pattern SKU_PATTERN = Pattern.compile(
      "^[A-Z0-9._-]+$");

  private ProductValidator() {
  }

  public static void validateCreation(
      UUID supplierId,
      String sku,
      String name,
      String description,
      BigDecimal price,
      ValidationNotification notification) {

    validateSupplierId(supplierId, notification);
    validateSku(sku, notification);
    validateName(name, notification);
    validateDescription(description, notification);
    validatePrice(price, notification);
  }

  private static void validateSupplierId(
      UUID supplierId,
      ValidationNotification notification) {

    if (supplierId == null) {
      notification.add(
          ValidationError.field(
              "PRODUCT_SUPPLIER_ID_REQUIRED",
              "supplierId",
              "Product supplier id is required"));
    }
  }

  private static void validateSku(
      String sku,
      ValidationNotification notification) {

    if (sku.isBlank()) {
      notification.add(
          ValidationError.field(
              "PRODUCT_SKU_REQUIRED",
              "sku",
              "Product sku is required"));

      return;
    }

    if (sku.length() > MAX_SKU_LENGTH) {
      notification.add(
          ValidationError.field(
              "PRODUCT_SKU_TOO_LONG",
              "sku",
              "Product sku must have at most 50 characters"));

      return;
    }

    if (!SKU_PATTERN.matcher(sku).matches()) {
      notification.add(
          ValidationError.field(
              "PRODUCT_SKU_INVALID",
              "sku",
              "Product sku contains invalid characters"));
    }
  }

  private static void validateName(
      String name,
      ValidationNotification notification) {

    if (name.isBlank()) {
      notification.add(
          ValidationError.field(
              "PRODUCT_NAME_REQUIRED",
              "name",
              "Product name is required"));

      return;
    }

    if (name.length() > MAX_NAME_LENGTH) {
      notification.add(
          ValidationError.field(
              "PRODUCT_NAME_TOO_LONG",
              "name",
              "Product name must have at most 150 characters"));
    }
  }

  private static void validateDescription(
      String description,
      ValidationNotification notification) {

    if (description.length() > MAX_DESCRIPTION_LENGTH) {
      notification.add(
          ValidationError.field(
              "PRODUCT_DESCRIPTION_TOO_LONG",
              "description",
              "Product description must have at most 500 characters"));
    }
  }

  private static void validatePrice(
      BigDecimal price,
      ValidationNotification notification) {

    if (price == null) {
      notification.add(
          ValidationError.field(
              "PRODUCT_PRICE_REQUIRED",
              "price",
              "Product price is required"));

      return;
    }

    if (price.signum() <= 0) {
      notification.add(
          ValidationError.field(
              "PRODUCT_PRICE_INVALID",
              "price",
              "Product price must be greater than zero"));
    }

    if (price.scale() > 2) {
      notification.add(
          ValidationError.field(
              "PRODUCT_PRICE_SCALE_INVALID",
              "price",
              "Product price must have at most two decimal places"));
    }
  }
}