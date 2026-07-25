package com.playground.vacation.core.users.application.service;

import java.util.List;
import java.util.Objects;

import com.playground.vacation.core.users.application.port.in.CreateUserOutput;
import com.playground.vacation.core.users.application.port.in.CreateUserUseCase;
import com.playground.vacation.core.users.application.port.out.UserRepository;
import com.playground.vacation.core.users.domain.model.User;
import com.playground.vacation.shared.application.result.UseCaseResult;
import com.playground.vacation.shared.domain.validation.ValidationError;
import com.playground.vacation.shared.domain.validation.ValidationNotification;

public final class CreateUserService implements CreateUserUseCase {

    private final UserRepository userRepository;

    public CreateUserService(UserRepository userRepository) {
        this.userRepository = Objects.requireNonNull(
                userRepository,
                "User repository is required");
    }

    @Override
    public UseCaseResult<CreateUserOutput> execute(
            CreateUserUseCase.CreateUserInput input) {
        if (input == null) {
            return UseCaseResult.validationFailure(
                    List.of(
                            ValidationError.global(
                                    "CREATE_USER_INPUT_REQUIRED",
                                    "Create user command is required")));
        }

        var notification = new ValidationNotification();

        var optionalUser = User.create(
        input.name(),
        input.email(),
        input.permissions(),
        notification);

        if (notification.hasErrors()) {
            return UseCaseResult.validationFailure(
                    notification.errors());
        }

        User user = optionalUser.orElseThrow(
                () -> new IllegalStateException(
                        "User creation returned no user without validation errors"));

        if (userRepository.findByEmail(user.email()).isPresent()) {
            return UseCaseResult.conflict(
                    ValidationError.field(
                            "USER_EMAIL_ALREADY_EXISTS",
                            "email",
                            "A user with this email already exists"));
        }

        userRepository.save(user);

        return UseCaseResult.success(
                CreateUserOutput.from(user));
    }
}
