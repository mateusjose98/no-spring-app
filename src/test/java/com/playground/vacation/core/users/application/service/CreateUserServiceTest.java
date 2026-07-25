package com.playground.vacation.core.users.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.playground.vacation.core.users.application.port.in.CreateUserUseCase.CreateUserInput;
import com.playground.vacation.core.users.application.port.out.UserRepository;
import com.playground.vacation.core.users.domain.model.User;
import com.playground.vacation.core.users.domain.model.UserPermission;
import com.playground.vacation.shared.application.result.ResultType;

@ExtendWith(MockitoExtension.class)
class CreateUserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Test
    void shouldCreateUser() {
        when(userRepository.findByEmail("john@example.com"))
                .thenReturn(Optional.empty());

        var service = new CreateUserService(userRepository);

        var input = new CreateUserInput(
                "John Doe",
                " JOHN@EXAMPLE.COM ",
                Set.of(UserPermission.USER_READ));

        var result = service.execute(input);

        assertTrue(result.isSuccess());
        assertFalse(result.isFailure());
        assertEquals(ResultType.SUCCESS, result.type());
        assertTrue(result.errors().isEmpty());

        var output = result.requiredData();

        assertNotNull(output.id());
        assertEquals("John Doe", output.name());
        assertEquals("john@example.com", output.email());
        assertTrue(output.active());
        assertEquals(Set.of(UserPermission.USER_READ), output.permissions());
        assertNotNull(output.createdAt());

        verify(userRepository).findByEmail("john@example.com");

        var userCaptor = ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(userCaptor.capture());

        var savedUser = userCaptor.getValue();

        assertEquals(output.id(), savedUser.id());
        assertEquals(output.name(), savedUser.name());
        assertEquals(output.email(), savedUser.email());
        assertEquals(output.active(), savedUser.active());
        assertEquals(output.permissions(), savedUser.permissions());
        assertEquals(output.createdAt(), savedUser.createdAt());
    }

    @Test
    void shouldReturnValidationFailureWhenInputIsNull() {
        var service = new CreateUserService(userRepository);

        var result = service.execute(null);

        assertTrue(result.isFailure());
        assertEquals(ResultType.VALIDATION_ERROR, result.type());
        assertEquals(1, result.errors().size());

        var error = result.errors().getFirst();

        assertEquals(
                "CREATE_USER_INPUT_REQUIRED",
                error.code());

        assertEquals(
                "Create user command is required",
                error.message());

        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldReturnAllValidationErrors() {
        var service = new CreateUserService(userRepository);

        var input = new CreateUserInput(
                null,
                "invalid-email");

        var result = service.execute(input);

        assertTrue(result.isFailure());
        assertEquals(ResultType.VALIDATION_ERROR, result.type());
        assertEquals(2, result.errors().size());

        assertTrue(result.errors().stream().anyMatch(error -> error.code().equals("USER_NAME_REQUIRED")
                && error.field().equals("name")));

        assertTrue(result.errors().stream().anyMatch(error -> error.code().equals("USER_EMAIL_INVALID")
                && error.field().equals("email")));

        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldNotAccessRepositoryWhenUserDataIsInvalid() {
        var service = new CreateUserService(userRepository);

        var input = new CreateUserInput(
                "Jo",
                "");

        var result = service.execute(input);

        assertTrue(result.isFailure());
        assertEquals(ResultType.VALIDATION_ERROR, result.type());

        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldReturnConflictWhenEmailAlreadyExists() {
        var existingUser = createValidUser(
                "Existing User",
                "john@example.com");

        when(userRepository.findByEmail("john@example.com"))
                .thenReturn(Optional.of(existingUser));

        var service = new CreateUserService(userRepository);

        var input = new CreateUserInput(
                "John Doe",
                "john@example.com");

        var result = service.execute(input);

        assertTrue(result.isFailure());
        assertEquals(ResultType.CONFLICT, result.type());
        assertEquals(1, result.errors().size());

        var error = result.errors().getFirst();

        assertEquals(
                "USER_EMAIL_ALREADY_EXISTS",
                error.code());

        assertEquals("email", error.field());

        assertEquals(
                "A user with this email already exists",
                error.message());

        verify(userRepository).findByEmail("john@example.com");
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRequireUserRepository() {
        var exception = assertThrows(
                NullPointerException.class,
                () -> new CreateUserService(null));

        assertEquals(
                "User repository is required",
                exception.getMessage());
    }

    private User createValidUser(
            String name,
            String email) {

        var notification = new com.playground.vacation.shared.domain.validation.ValidationNotification();

        return User.create(name, email, notification)
                .orElseThrow();
    }
}
