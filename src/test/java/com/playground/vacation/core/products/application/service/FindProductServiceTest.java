package com.playground.vacation.core.products.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.playground.vacation.core.products.application.port.out.ProductRepository;
import com.playground.vacation.core.products.domain.model.Product;
import com.playground.vacation.shared.application.result.ResultType;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

@ExtendWith(MockitoExtension.class)
class FindProductServiceTest {

  @Mock
  private ProductRepository repository;

  @Test
  void shouldFindProductById() {
    var product = product();
    when(repository.findById(product.id())).thenReturn(Optional.of(product));

    var result = new FindProductService(repository).byId(product.id());

    assertTrue(result.isSuccess());
    assertEquals(product.id(), result.requiredData().id());
    verify(repository).findById(product.id());
  }

  @Test
  void shouldRejectNullIdWithoutQueryingRepository() {
    var result = new FindProductService(repository).byId(null);

    assertEquals(ResultType.VALIDATION_ERROR, result.type());
    assertEquals("PRODUCT_ID_REQUIRED", result.errors().getFirst().code());
    verifyNoInteractions(repository);
  }

  @Test
  void shouldReturnNotFoundForUnknownProduct() {
    var id = UUID.randomUUID();
    when(repository.findById(id)).thenReturn(Optional.empty());

    var result = new FindProductService(repository).byId(id);

    assertEquals(ResultType.NOT_FOUND, result.type());
    assertEquals("PRODUCT_NOT_FOUND", result.errors().getFirst().code());
  }

  @Test
  void shouldFindProductsByNormalizedName() {
    when(repository.findByNameContaining("Notebook Pro")).thenReturn(List.of(product()));

    var result = new FindProductService(repository).byName("  Notebook   Pro ");

    assertTrue(result.isSuccess());
    assertEquals(1, result.requiredData().size());
    verify(repository).findByNameContaining("Notebook Pro");
  }

  private Product product() {
    return Product.create(UUID.randomUUID(), "NOTEBOOK-001", "Notebook Pro", "Description",
        new BigDecimal("10.00"), new ValidationNotification()).orElseThrow();
  }
}
