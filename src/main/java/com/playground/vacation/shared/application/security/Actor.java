package com.playground.vacation.shared.application.security;

import java.util.Set;

/** Transport-independent identity that initiates an application action. */
public sealed interface Actor permits AuthenticatedActor, ServiceActor, SystemActor {

  String auditId();

  Set<String> capabilities();

  default boolean hasCapability(String capability) {
    return capabilities().contains(capability);
  }

  default boolean hasPermission(String permission) {
    return hasCapability(permission);
  }
}
