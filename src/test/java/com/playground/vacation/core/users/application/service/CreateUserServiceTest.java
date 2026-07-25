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

import org.junit.jupiter.api.BeforeEach;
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
import com.playground.vacation.shared.security.Argon2PasswordHasher;

@ExtendWith(MockitoExtension.class)
class CreateUserServiceTest {

        @Mock
        private UserRepository userRepository;

        @Mock
        private Argon2PasswordHasher passwordHasher;

        private CreateUserService service;

        @BeforeEach
        void setUp() {
                service = new CreateUserService(userRepository, passwordHasher);
        }

        @Test
        void shouldCreateUser() {
                when(userRepository.findByEmail("john@example.com"))
                                .thenReturn(Optional.empty());
                when(passwordHasher.hash(any()))
                                .thenReturn("$argon2id$v=19$m=65536,t=3,p=1$hashed");

                var input = new CreateUserInput(
                                "John Doe",
                                " JOHN@EXAMPLE.COM ",
                                "ValidPass1!",
                                Set.of(UserPermission.USER_READ),
                                null);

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
                assertTrue(savedUser.active());
                assertEquals(output.permissions(), savedUser.permissions());
                assertNotNull(savedUser.createdAt());
                assertTrue(savedUser.passwordHash().isPresent());
        }

        @Test
        void shouldReturnValidationFailureWhenInputIsNull() {
                var result = service.execute(null);

                assertTrue(result.isFailure());
                assertEquals(ResultType.VALIDATION_ERROR, result.type());
                assertEquals(1, result.errors().size());

                var error = result.errors().getFirst();
                assertEquals("CREATE_USER_INPUT_REQUIRED", error.code());
                assertEquals("Create user command is required", error.message());

                verifyNoInteractions(userRepository);
        }

        @Test
        void shouldReturnAllDomainValidationErrors() {
                // valid password, blank name and invalid email → 2 domain errors
                var input = new CreateUserInput(null, "invalid-email", "ValidPass1!", Set.of(), null);

                var result = service.execute(input);

                assertTrue(result.isFailure());
                assertEquals(ResultType.VALIDATION_ERROR, result.type());
                assertEquals(2, result.errors().size());

                assertTrue(result.errors().stream().anyMatch(
                                e -> e.code().equals("USER_NAME_REQUIRED") && e.field().equals("name")));
                assertTrue(result.errors().stream().anyMatch(
                                e -> e.code().equals("USER_EMAIL_INVALID") && e.field().equals("email")));

                verifyNoInteractions(userRepository);
        }

        @Test
        void shouldReturnPasswordValidationError() {
                // valid domain fields, missing password
                var input = new CreateUserInput("John Doe", "john@example.com", null, Set.of(), null);

                var result = service.execute(input);

                assertTrue(result.isFailure());
                assertEquals(ResultType.VALIDATION_ERROR, result.type());
                assertEquals(1, result.errors().size());
                assertEquals("USER_PASSWORD_REQUIRED", result.errors().getFirst().code());

                verifyNoInteractions(userRepository);
        }

        @Test
        void shouldNotAccessRepositoryWhenUserDataIsInvalid() {
                var input = new CreateUserInput("Jo", "", "ValidPass1!", Set.of(), null);

                var result = service.execute(input);

                assertTrue(result.isFailure());
                assertEquals(ResultType.VALIDATION_ERROR, result.type());
                verifyNoInteractions(userRepository);
        }

        @Test
        void shouldReturnConflictWhenEmailAlreadyExists() {
                var existingUser = createValidUser("Existing User", "john@example.com");
                when(userRepository.findByEmail("john@example.com"))
                                .thenReturn(Optional.of(existingUser));

                var input = new CreateUserInput(
                                "John Doe", "john@example.com", "ValidPass1!", Set.of(), null);

                var result = service.execute(input);

                assertTrue(result.isFailure());
                assertEquals(ResultType.CONFLICT, result.type());
                assertEquals(1, result.errors().size());

                var error = result.errors().getFirst();
                assertEquals("USER_EMAIL_ALREADY_EXISTS", error.code());
                assertEquals("email", error.field());

                verify(userRepository).findByEmail("john@example.com");
                verify(userRepository, never()).save(any());
        }

        @Test
        void shouldReturnForbiddenWhenCallerLacksUserWritePermission() {
                var callerId = java.util.UUID.randomUUID();
                var caller = createValidUser("Caller", "caller@example.com");
                when(userRepository.findById(callerId)).thenReturn(Optional.of(caller));

                var input = new CreateUserInput(
                                "John Doe", "john@example.com", "ValidPass1!", Set.of(), callerId);

                var result = service.execute(input);

                assertTrue(result.isFailure());
                assertEquals(ResultType.FORBIDDEN, result.type());
                assertEquals("USER_WRITE_PERMISSION_REQUIRED", result.errors().getFirst().code());

                verify(userRepository, never()).save(any());
        }

        @Test
        void shouldRequireUserRepository() {
                var exception = assertThrows(
                                NullPointerException.class,
                                () -> new CreateUserService(null, passwordHasher));

                assertEquals("User repository is required", exception.getMessage());
        }

        @Test
        void shouldRequirePasswordHasher() {
                var exception = assertThrows(
                                NullPointerException.class,
                                () -> new CreateUserService(userRepository, null));

                assertEquals("Password hasher is required", exception.getMessage());
        }

        private User createValidUser(String name, String email) {
                var notification = new com.playground.vacation.shared.domain.validation.ValidationNotification();
                return User.create(name, email, notification).orElseThrow();
        }

}