package com.playground.vacation.core.inventory.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.playground.vacation.core.inventory.application.port.in.RegisterStockEntryOutput;
import com.playground.vacation.core.inventory.application.port.in.RegisterStockEntryUseCase.RegisterStockEntryInput;
import com.playground.vacation.core.inventory.application.port.out.InventoryTransaction;
import com.playground.vacation.core.inventory.application.port.out.InventoryUnitOfWork;
import com.playground.vacation.core.inventory.domain.model.InventoryMovement;
import com.playground.vacation.shared.application.result.ResultType;

@ExtendWith(MockitoExtension.class)
class RegisterStockEntryServiceTest {

  @Mock
  private InventoryUnitOfWork unitOfWork;

  @Mock
  private InventoryTransaction transaction;

  private RegisterStockEntryService service;

  @BeforeEach
  void setUp() {
    service = new RegisterStockEntryService(unitOfWork);
  }

  @Test
  void shouldRegisterEntryForExistingUserAndProduct() {
    var productId = UUID.randomUUID();
    var userId = UUID.randomUUID();

    executeWorkUsingTransaction();
    when(transaction.productExists(productId)).thenReturn(true);
    when(transaction.userExists(userId)).thenReturn(true);
    when(transaction.findBalanceForUpdate(productId))
        .thenReturn(Optional.empty());

    var result = service.execute(new RegisterStockEntryInput(
        productId,
        userId,
        10,
        "Initial stock"));

    assertTrue(result.isSuccess());

    RegisterStockEntryOutput output = result.requiredData();

    assertEquals(productId, output.productId());
    assertEquals(userId, output.userId());
    assertEquals(10, output.quantityAdded());
    assertEquals(10, output.currentQuantity());

    var movementCaptor = ArgumentCaptor.forClass(
        InventoryMovement.class);

    verify(transaction).saveMovement(movementCaptor.capture());
    verify(transaction).insertBalance(any());

    assertEquals(userId, movementCaptor.getValue().userId());
  }

  @Test
  void shouldReturnValidationErrorWithoutExecutingTransactionWhenUserIsMissing() {
    var result = service.execute(new RegisterStockEntryInput(
        UUID.randomUUID(),
        null,
        10,
        "Initial stock"));

    assertTrue(result.isFailure());
    assertEquals(ResultType.VALIDATION_ERROR, result.type());
    assertEquals(
        "INVENTORY_USER_ID_REQUIRED",
        result.errors().getFirst().code());

    verifyNoInteractions(unitOfWork);
  }

  @Test
  void shouldReturnNotFoundWhenUserDoesNotExist() {
    var productId = UUID.randomUUID();
    var userId = UUID.randomUUID();

    executeWorkUsingTransaction();
    when(transaction.productExists(productId)).thenReturn(true);
    when(transaction.userExists(userId)).thenReturn(false);

    var result = service.execute(new RegisterStockEntryInput(
        productId,
        userId,
        10,
        "Initial stock"));

    assertTrue(result.isFailure());
    assertEquals(ResultType.NOT_FOUND, result.type());
    assertEquals(
        "INVENTORY_USER_NOT_FOUND",
        result.errors().getFirst().code());
    assertEquals("userId", result.errors().getFirst().field());

    verify(transaction, never()).findBalanceForUpdate(any());
    verify(transaction, never()).saveMovement(any());
  }

  @SuppressWarnings("unchecked")
  private void executeWorkUsingTransaction() {
    when(unitOfWork.execute(any())).thenAnswer(invocation -> {
      Function<InventoryTransaction, ?> work = invocation.getArgument(0);
      return work.apply(transaction);
    });
  }
}
