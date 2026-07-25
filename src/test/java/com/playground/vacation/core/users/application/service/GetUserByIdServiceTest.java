package com.playground.vacation.core.users.application.service;

import java.util.Optional;
import java.util.UUID;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.playground.vacation.core.users.application.port.in.GetUserByIdUseCase.GetUserByIdInput;
import com.playground.vacation.core.users.application.port.out.UserRepository;
import com.playground.vacation.core.users.domain.model.User;
import com.playground.vacation.core.users.domain.model.UserPermission;
import com.playground.vacation.shared.application.result.ResultType;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

@ExtendWith(MockitoExtension.class)
class GetUserByIdServiceTest {

  @Mock
  private UserRepository userRepository;

  private GetUserByIdService service;

  @BeforeEach
  void setUp() {
    service = new GetUserByIdService(userRepository);
  }

  @Test
  void shouldGetUserById() {
    var notification = new ValidationNotification();

    var user = User.create(
        "John Doe",
        "john.doe@example.com",
        Set.of(UserPermission.INVENTORY_READ),
        notification)
        .orElseThrow();

    when(userRepository.findById(user.id()))
        .thenReturn(Optional.of(user));

    var result = service.execute(
        new GetUserByIdInput(user.id()));

    assertTrue(result.isSuccess());

    var output = result.requiredData();

    assertEquals(user.id(), output.id());
    assertEquals(user.name(), output.name());
    assertEquals(user.email(), output.email());
    assertEquals(user.active(), output.active());
    assertEquals(user.permissions(), output.permissions());
    assertEquals(user.createdAt(), output.createdAt());
  }

  @Test
  void shouldReturnValidationErrorWhenInputIsNull() {
    var result = service.execute(null);

    assertEquals(
        ResultType.VALIDATION_ERROR,
        result.type());

    assertFalse(result.isSuccess());
    assertTrue(result.data().isEmpty());
    assertEquals(1, result.errors().size());

    var error = result.errors().getFirst();

    assertEquals(
        "GET_USER_BY_ID_INPUT_REQUIRED",
        error.code());

    assertEquals(
        "Get user by id input is required",
        error.message());
  }

  @Test
  void shouldReturnValidationErrorWhenIdIsNull() {
    var result = service.execute(
        new GetUserByIdInput(null));

    assertEquals(
        ResultType.VALIDATION_ERROR,
        result.type());

    assertFalse(result.isSuccess());
    assertTrue(result.data().isEmpty());
    assertEquals(1, result.errors().size());

    var error = result.errors().getFirst();

    assertEquals(
        "USER_ID_REQUIRED",
        error.code());

    assertEquals(
        "id",
        error.field());

    assertEquals(
        "User id is required",
        error.message());

    verifyNoInteractions(userRepository);
  }

  @Test
  void shouldReturnNotFoundWhenUserDoesNotExist() {
    var id = UUID.randomUUID();

    when(userRepository.findById(id))
        .thenReturn(Optional.empty());

    var result = service.execute(
        new GetUserByIdInput(id));

    assertEquals(
        ResultType.NOT_FOUND,
        result.type());

    assertFalse(result.isSuccess());
    assertTrue(result.data().isEmpty());
    assertEquals(1, result.errors().size());

    var error = result.errors().getFirst();

    assertEquals(
        "USER_NOT_FOUND",
        error.code());

    assertEquals(
        "id",
        error.field());

    assertEquals(
        "User was not found",
        error.message());

    verify(userRepository).findById(id);
  }
}
