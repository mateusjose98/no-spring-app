package com.playground.vacation.core.users.application.port.in;

import java.time.Instant;
import java.util.UUID;

import com.playground.vacation.core.users.domain.model.User;

public record CreateUserOutput(
    UUID id,
    String name,
    String email,
    boolean active,
    Instant createdAt) {

  public static CreateUserOutput from(User user) {
    return new CreateUserOutput(
        user.id(),
        user.name(),
        user.email(),
        user.active(),
        user.createdAt());
  }
}