package com.playground.vacation.shared.application.security;

import java.util.Objects;
import java.util.Set;

/** Identity issued to an external integration, independent of human users. */
public record ServiceActor(String serviceId, Set<String> capabilities) implements Actor {
  public ServiceActor {
    if (serviceId == null || serviceId.isBlank()) {
      throw new IllegalArgumentException("Service id is required");
    }
    capabilities = Set.copyOf(Objects.requireNonNull(capabilities, "Capabilities are required"));
  }
  @Override public String auditId() { return "service:" + serviceId; }
}
