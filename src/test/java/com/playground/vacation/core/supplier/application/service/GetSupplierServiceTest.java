package com.playground.vacation.core.supplier.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.playground.vacation.core.supplier.application.port.out.SupplierRepository;
import com.playground.vacation.core.supplier.domain.model.Supplier;
import com.playground.vacation.shared.application.result.ResultType;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

@ExtendWith(MockitoExtension.class)
class GetSupplierServiceTest {

  @Mock
  private SupplierRepository repository;

  @Test
  void shouldFindSupplierById() {
    var supplier = supplier();
    when(repository.findById(supplier.id())).thenReturn(Optional.of(supplier));

    var result = new GetSupplierService(repository).byId(supplier.id());

    assertTrue(result.isSuccess());
    assertEquals(supplier.id(), result.requiredData().id());
    verify(repository).findById(supplier.id());
  }

  @Test
  void shouldRejectMissingIdWithoutQueryingRepository() {
    var result = new GetSupplierService(repository).byId(null);

    assertEquals(ResultType.VALIDATION_ERROR, result.type());
    assertEquals("SUPPLIER_ID_REQUIRED", result.errors().getFirst().code());
    verifyNoInteractions(repository);
  }

  @Test
  void shouldFindSupplierByNormalizedTaxId() {
    var supplier = supplier();
    when(repository.findByTaxId("12345678000195")).thenReturn(Optional.of(supplier));

    var result = new GetSupplierService(repository).byTaxId("12.345.678/0001-95");

    assertTrue(result.isSuccess());
    assertEquals(supplier.id(), result.requiredData().id());
    verify(repository).findByTaxId("12345678000195");
  }

  @Test
  void shouldReturnNotFoundForUnknownTaxId() {
    when(repository.findByTaxId("12345678000195")).thenReturn(Optional.empty());

    var result = new GetSupplierService(repository).byTaxId("12345678000195");

    assertEquals(ResultType.NOT_FOUND, result.type());
    assertEquals("SUPPLIER_NOT_FOUND", result.errors().getFirst().code());
    assertEquals("taxId", result.errors().getFirst().field());
  }

  private Supplier supplier() {
    return Supplier.create("Acme", "12345678000195", "acme@example.com",
        new ValidationNotification()).orElseThrow();
  }
}
