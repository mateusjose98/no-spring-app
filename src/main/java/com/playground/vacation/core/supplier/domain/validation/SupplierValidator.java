package com.playground.vacation.core.supplier.domain.validation;

import java.util.regex.Pattern;

import com.playground.vacation.shared.domain.validation.ValidationError;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

public final class SupplierValidator {

  private static final int MAX_NAME_LENGTH = 150;

  private static final Pattern EMAIL_PATTERN = Pattern.compile(
      "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

  private SupplierValidator() {
  }

  public static void validateCreation(
      String name,
      String taxId,
      String email,
      ValidationNotification notification) {

    validateName(name, notification);
    validateTaxId(taxId, notification);
    validateEmail(email, notification);
  }

  private static void validateName(
      String name,
      ValidationNotification notification) {

    if (name.isBlank()) {
      notification.add(
          ValidationError.field(
              "SUPPLIER_NAME_REQUIRED",
              "name",
              "Supplier name is required"));

      return;
    }

    if (name.length() > MAX_NAME_LENGTH) {
      notification.add(
          ValidationError.field(
              "SUPPLIER_NAME_TOO_LONG",
              "name",
              "Supplier name must have at most 150 characters"));
    }
  }

  private static void validateTaxId(
      String taxId,
      ValidationNotification notification) {

    if (taxId.isBlank()) {
      notification.add(
          ValidationError.field(
              "SUPPLIER_TAX_ID_REQUIRED",
              "taxId",
              "Supplier tax id is required"));

      return;
    }

    if (taxId.length() != 11 && taxId.length() != 14) {
      notification.add(
          ValidationError.field(
              "SUPPLIER_TAX_ID_INVALID",
              "taxId",
              "Supplier tax id must contain 11 or 14 digits"));
    }
  }

  private static void validateEmail(
      String email,
      ValidationNotification notification) {

    if (email.isBlank()) {
      notification.add(
          ValidationError.field(
              "SUPPLIER_EMAIL_REQUIRED",
              "email",
              "Supplier email is required"));

      return;
    }

    if (!EMAIL_PATTERN.matcher(email).matches()) {
      notification.add(
          ValidationError.field(
              "SUPPLIER_EMAIL_INVALID",
              "email",
              "Supplier email is invalid"));
    }
  }
}