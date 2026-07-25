package com.playground.vacation.core.users.application.service;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import com.playground.vacation.core.users.application.port.in.CreateUserOutput;
import com.playground.vacation.core.users.application.port.in.CreateUserUseCase;
import com.playground.vacation.core.users.application.port.out.UserRepository;
import com.playground.vacation.core.users.domain.model.User;
import com.playground.vacation.core.users.domain.model.UserPermission;
import com.playground.vacation.core.users.domain.validation.UserCredentialValidator;
import com.playground.vacation.shared.application.result.UseCaseResult;
import com.playground.vacation.shared.application.security.AuthenticatedActor;
import com.playground.vacation.shared.application.security.SystemActor;
import com.playground.vacation.shared.domain.validation.ValidationError;
import com.playground.vacation.shared.domain.validation.ValidationNotification;
import com.playground.vacation.shared.security.Argon2PasswordHasher;

public final class CreateUserService implements CreateUserUseCase {

        private final UserRepository userRepository;
        private final Argon2PasswordHasher passwordHasher;

        public CreateUserService(
                        UserRepository userRepository,
                        Argon2PasswordHasher passwordHasher) {
                this.userRepository = Objects.requireNonNull(
                                userRepository, "User repository is required");
                this.passwordHasher = Objects.requireNonNull(
                                passwordHasher, "Password hasher is required");
        }

        @Override
        public UseCaseResult<CreateUserOutput> execute(
                        CreateUserUseCase.CreateUserInput input) {

                if (input == null) {
                        return UseCaseResult.validationFailure(
                                        List.of(ValidationError.global(
                                                        "CREATE_USER_INPUT_REQUIRED",
                                                        "Create user command is required")));
                }

                // Validate all fields before touching the repository.
                var notification = new ValidationNotification();
                UserCredentialValidator.validatePassword(input.password(), notification);
                User.validateFields(input.name(), input.email(), notification);

                if (notification.hasErrors()) {
                        return UseCaseResult.validationFailure(notification.errors());
                }
                if (input.actor() == null) {
                        return UseCaseResult.unauthorized(ValidationError.global(
                                        "ACTOR_REQUIRED", "Authenticated actor is required"));
                }
                if (!(input.actor() instanceof SystemActor)) {
                        var actor = (AuthenticatedActor) input.actor();
                        if (!actor.hasPermission(UserPermission.USER_WRITE.name())) {
                                return UseCaseResult.forbidden(ValidationError.global(
                                                "USER_WRITE_PERMISSION_REQUIRED",
                                                "Caller does not have USER_WRITE permission"));
                        }
                        var requestedPermissions = input.permissions() == null ? Set.<UserPermission>of()
                                        : input.permissions();
                        if (!actor.permissions().containsAll(requestedPermissions.stream()
                                        .map(UserPermission::name).collect(java.util.stream.Collectors.toSet()))) {
                                return UseCaseResult.forbidden(ValidationError.global(
                                                "USER_PERMISSION_GRANT_FORBIDDEN",
                                                "Caller cannot grant permissions it does not have"));
                        }
                }

                // Normalise email for the uniqueness check (mirrors User.create() internals).
                var normalizedEmail = input.email() == null
                                ? ""
                                : input.email().trim().toLowerCase(Locale.ROOT);

                if (userRepository.findByEmail(normalizedEmail).isPresent()) {
                        return UseCaseResult.conflict(
                                        ValidationError.field(
                                                        "USER_EMAIL_ALREADY_EXISTS",
                                                        "email",
                                                        "A user with this email already exists"));
                }

                // Hash only after all validations pass (avoid expensive Argon2 on invalid
                // input).
                String passwordHash = passwordHasher.hash(input.password().toCharArray());

                var createNotification = new ValidationNotification();
                var userOpt = User.create(
                                input.name(),
                                input.email(),
                                input.permissions(),
                                passwordHash,
                                createNotification);

                User user = userOpt.orElseThrow(
                                () -> new IllegalStateException(
                                                "User creation with hash returned no user without errors"));

                userRepository.save(user);
                return UseCaseResult.success(CreateUserOutput.from(user));
        }
}
