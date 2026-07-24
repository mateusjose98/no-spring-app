package com.playground.vacation.core.users.exception;

public final class UserEmailAlreadyExistsException
        extends RuntimeException {

    public UserEmailAlreadyExistsException(String email) {
        super("A user with email '%s' already exists".formatted(email));
    }
}
