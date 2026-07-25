package com.playground.vacation.core.inventory.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.playground.vacation.core.inventory.application.port.in.RegisterStockExitUseCase.RegisterStockExitInput;
import com.playground.vacation.core.inventory.application.port.out.InventoryTransaction;
import com.playground.vacation.core.inventory.application.port.out.InventoryUnitOfWork;
import com.playground.vacation.core.inventory.domain.model.InventoryBalance;
import com.playground.vacation.shared.application.result.ResultType;

@ExtendWith(MockitoExtension.class)
class RegisterStockExitServiceTest {

  @Mock
  private InventoryUnitOfWork unitOfWork;
  @Mock
  private InventoryTransaction transaction;

  private RegisterStockExitService service;

  @BeforeEach
  void setUp() {
    service = new RegisterStockExitService(unitOfWork);
  }

  @Test
  void shouldRegisterExitAndUpdateBalance() {
    var productId = UUID.randomUUID();
    var userId = UUID.randomUUID();
    executeWorkUsingTransaction();
    when(transaction.productExists(productId)).thenReturn(true);
    when(transaction.userExists(userId)).thenReturn(true);
    when(transaction.findBalanceForUpdate(productId)).thenReturn(Optional.of(
        InventoryBalance.restore(productId, 10, Instant.now())));

    var result = service.execute(new RegisterStockExitInput(productId, userId, 4, "Sale"));

    assertEquals(ResultType.SUCCESS, result.type());
    assertEquals(4, result.requiredData().quantityRemoved());
    assertEquals(6, result.requiredData().currentQuantity());
    verify(transaction).saveMovement(any());
    verify(transaction).updateBalance(any());
  }

  @Test
  void shouldNotStartTransactionForInvalidInput() {
    var result = service.execute(new RegisterStockExitInput(null, UUID.randomUUID(), 0, ""));

    assertEquals(ResultType.VALIDATION_ERROR, result.type());
    assertEquals(3, result.errors().size());
    verifyNoInteractions(unitOfWork);
  }

  @Test
  void shouldReturnNotFoundWhenProductDoesNotExist() {
    executeWorkUsingTransaction();
    when(transaction.productExists(any())).thenReturn(false);

    var result = service.execute(new RegisterStockExitInput(UUID.randomUUID(), UUID.randomUUID(), 1, "Sale"));

    assertEquals(ResultType.NOT_FOUND, result.type());
    assertEquals("INVENTORY_PRODUCT_NOT_FOUND", result.errors().getFirst().code());
    verify(transaction, never()).saveMovement(any());
  }

  @Test
  void shouldRejectExitWhenBalanceIsInsufficientWithoutPersistingMovement() {
    var productId = UUID.randomUUID();
    var userId = UUID.randomUUID();
    executeWorkUsingTransaction();
    when(transaction.productExists(productId)).thenReturn(true);
    when(transaction.userExists(userId)).thenReturn(true);
    when(transaction.findBalanceForUpdate(productId)).thenReturn(Optional.of(
        InventoryBalance.restore(productId, 3, Instant.now())));

    var result = service.execute(new RegisterStockExitInput(productId, userId, 4, "Sale"));

    assertEquals(ResultType.VALIDATION_ERROR, result.type());
    assertEquals("INVENTORY_INSUFFICIENT_STOCK", result.errors().getFirst().code());
    verify(transaction, never()).saveMovement(any());
    verify(transaction, never()).updateBalance(any());
  }

  @SuppressWarnings("unchecked")
  private void executeWorkUsingTransaction() {
    when(unitOfWork.execute(any())).thenAnswer(invocation -> {
      Function<InventoryTransaction, ?> work = invocation.getArgument(0);
      return work.apply(transaction);
    });
  }
}
