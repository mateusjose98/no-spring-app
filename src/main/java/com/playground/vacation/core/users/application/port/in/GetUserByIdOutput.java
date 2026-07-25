package com.playground.vacation.core.users.application.port.in;

import java.time.Instant;
import java.util.UUID;
import java.util.Set;

import com.playground.vacation.core.users.domain.model.UserPermission;

import com.playground.vacation.core.users.domain.model.User;

public record GetUserByIdOutput(
    UUID id,
    String name,
    String email,
    boolean active,
    Set<UserPermission> permissions,
    Instant createdAt) {

  public static GetUserByIdOutput from(User user) {
    return new GetUserByIdOutput(
        user.id(),
        user.name(),
        user.email(),
        user.active(),
        user.permissions(),
        user.createdAt());
  }
}
