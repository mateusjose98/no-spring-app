package com.playground.vacation.shared.application.security;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public record AuthenticatedActor(
    UUID userId,
    UUID sessionId,
    Set<String> permissions) implements Actor {

  public AuthenticatedActor {
    Objects.requireNonNull(userId, "User id is required");
    Objects.requireNonNull(sessionId, "Session id is required");
    permissions = Set.copyOf(Objects.requireNonNull(permissions, "Permissions are required"));
  }

  @Override
  public String auditId() {
    return "user:" + userId;
  }

  @Override
  public Set<String> capabilities() {
    return permissions;
  }
}
