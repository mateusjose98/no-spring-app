package com.playground.vacation.core.products.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.playground.vacation.core.products.application.port.in.CreateProductUseCase.CreateProductInput;
import com.playground.vacation.core.products.application.port.out.ProductRepository;
import com.playground.vacation.core.products.domain.model.Product;
import com.playground.vacation.core.supplier.application.port.out.SupplierRepository;
import com.playground.vacation.core.supplier.domain.model.Supplier;
import com.playground.vacation.shared.application.result.ResultType;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

@ExtendWith(MockitoExtension.class)
class CreateProductServiceTest {

  @Mock
  private ProductRepository productRepository;

  @Mock
  private SupplierRepository supplierRepository;

  @Test
  void shouldCreateNormalizedProductForExistingSupplier() {
    var supplierId = UUID.randomUUID();
    when(supplierRepository.findById(supplierId)).thenReturn(Optional.of(existingSupplier()));
    when(productRepository.findBySku("NOTEBOOK-001")).thenReturn(Optional.empty());

    var result = service().execute(new CreateProductInput(
        supplierId, " notebook-001 ", " Notebook   Pro ", " Business  notebook ",
        new BigDecimal("3999.9")));

    assertTrue(result.isSuccess());
    assertEquals("NOTEBOOK-001", result.requiredData().sku());
    assertEquals("Notebook Pro", result.requiredData().name());
    assertEquals(new BigDecimal("3999.90"), result.requiredData().price());
    verify(productRepository).save(any(Product.class));
  }

  @Test
  void shouldNotAccessRepositoriesForInvalidProduct() {
    var result = service().execute(new CreateProductInput(
        null, "", "", "", new BigDecimal("-1")));

    assertEquals(ResultType.VALIDATION_ERROR, result.type());
    verifyNoInteractions(productRepository, supplierRepository);
  }

  @Test
  void shouldReturnNotFoundWhenSupplierDoesNotExist() {
    var supplierId = UUID.randomUUID();
    when(supplierRepository.findById(supplierId)).thenReturn(Optional.empty());

    var result = service().execute(validInput(supplierId));

    assertEquals(ResultType.NOT_FOUND, result.type());
    assertEquals("PRODUCT_SUPPLIER_NOT_FOUND", result.errors().getFirst().code());
    verifyNoInteractions(productRepository);
  }

  @Test
  void shouldReturnConflictWhenSkuAlreadyExists() {
    var supplierId = UUID.randomUUID();
    when(supplierRepository.findById(supplierId)).thenReturn(Optional.of(existingSupplier()));
    when(productRepository.findBySku("NOTEBOOK-001")).thenReturn(Optional.of(existingProduct(supplierId)));

    var result = service().execute(validInput(supplierId));

    assertEquals(ResultType.CONFLICT, result.type());
    assertEquals("PRODUCT_SKU_ALREADY_EXISTS", result.errors().getFirst().code());
    verify(productRepository, never()).save(any());
  }

  private CreateProductService service() {
    return new CreateProductService(productRepository, supplierRepository);
  }

  private CreateProductInput validInput(UUID supplierId) {
    return new CreateProductInput(supplierId, "NOTEBOOK-001", "Notebook Pro", "Business notebook",
        new BigDecimal("3999.90"));
  }

  private Supplier existingSupplier() {
    return Supplier.create("Acme", "12345678000195", "acme@example.com",
        new ValidationNotification()).orElseThrow();
  }

  private Product existingProduct(UUID supplierId) {
    return Product.create(supplierId, "NOTEBOOK-001", "Notebook", "Description",
        new BigDecimal("1.00"), new ValidationNotification()).orElseThrow();
  }
}
