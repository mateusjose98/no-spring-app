package com.playground.vacation.core.supplier.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.playground.vacation.core.supplier.application.port.in.CreateSupplierUseCase.CreateSupplierInput;
import com.playground.vacation.core.supplier.application.port.out.SupplierRepository;
import com.playground.vacation.core.supplier.domain.model.Supplier;
import com.playground.vacation.shared.application.result.ResultType;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

@ExtendWith(MockitoExtension.class)
class CreateSupplierServiceTest {

  @Mock
  private SupplierRepository supplierRepository;

  @Test
  void shouldCreateNormalizedSupplier() {
    when(supplierRepository.findByTaxId("12345678000195"))
        .thenReturn(Optional.empty());
    when(supplierRepository.findByEmail("contact@acme.com"))
        .thenReturn(Optional.empty());

    var result = new CreateSupplierService(supplierRepository).execute(
        new CreateSupplierInput(
            "  Acme   Supplies  ",
            "12.345.678/0001-95",
            " CONTACT@ACME.COM "));

    assertTrue(result.isSuccess());
    assertEquals("Acme Supplies", result.requiredData().name());
    assertEquals("12345678000195", result.requiredData().taxId());
    assertEquals("contact@acme.com", result.requiredData().email());
    verify(supplierRepository).save(any(Supplier.class));
  }

  @Test
  void shouldNotAccessRepositoryForInvalidInput() {
    var result = new CreateSupplierService(supplierRepository).execute(
        new CreateSupplierInput("", "123", "invalid-email"));

    assertEquals(ResultType.VALIDATION_ERROR, result.type());
    assertEquals(3, result.errors().size());
    verifyNoInteractions(supplierRepository);
  }

  @Test
  void shouldReturnConflictWhenTaxIdAlreadyExists() {
    when(supplierRepository.findByTaxId("12345678000195"))
        .thenReturn(Optional.of(existingSupplier()));

    var result = new CreateSupplierService(supplierRepository).execute(validInput());

    assertEquals(ResultType.CONFLICT, result.type());
    assertEquals("SUPPLIER_TAX_ID_ALREADY_EXISTS", result.errors().getFirst().code());
    verify(supplierRepository, never()).save(any());
  }

  @Test
  void shouldReturnConflictWhenEmailAlreadyExists() {
    when(supplierRepository.findByTaxId("12345678000195"))
        .thenReturn(Optional.empty());
    when(supplierRepository.findByEmail("contact@acme.com"))
        .thenReturn(Optional.of(existingSupplier()));

    var result = new CreateSupplierService(supplierRepository).execute(validInput());

    assertEquals(ResultType.CONFLICT, result.type());
    assertEquals("SUPPLIER_EMAIL_ALREADY_EXISTS", result.errors().getFirst().code());
    verify(supplierRepository, never()).save(any());
  }

  private CreateSupplierInput validInput() {
    return new CreateSupplierInput("Acme Supplies", "12345678000195", "contact@acme.com");
  }

  private Supplier existingSupplier() {
    return Supplier.create("Existing", "12345678000195", "existing@example.com",
        new ValidationNotification()).orElseThrow();
  }
}
