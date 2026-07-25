package com.playground.vacation.shared.application.security;

import java.util.Set;

/** Explicit actor for trusted startup and maintenance workflows. */
public enum SystemActor implements Actor {
  BOOTSTRAP(Set.of("USER_WRITE", "INVENTORY_WRITE")),
  STOCK_IMPORT(Set.of("INVENTORY_WRITE"));

  private final java.util.Set<String> capabilities;
  SystemActor(java.util.Set<String> capabilities) { this.capabilities = capabilities; }
  @Override public String auditId() { return "system:" + name().toLowerCase(java.util.Locale.ROOT); }
  @Override public java.util.Set<String> capabilities() { return capabilities; }
}
