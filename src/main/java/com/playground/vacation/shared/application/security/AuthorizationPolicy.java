package com.playground.vacation.shared.application.security;

import com.playground.vacation.shared.application.result.UseCaseResult;
import com.playground.vacation.shared.domain.validation.ValidationError;

/** Central application policy for capability-based authorization. */
public final class AuthorizationPolicy {
  private AuthorizationPolicy() { }

  public static <T> UseCaseResult<T> require(Actor actor, String capability) {
    if (actor == null) {
      return UseCaseResult.unauthorized(ValidationError.global("ACTOR_REQUIRED", "Action actor is required"));
    }
    if (!actor.hasCapability(capability)) {
      return UseCaseResult.forbidden(ValidationError.global(
          "CAPABILITY_REQUIRED", "Actor does not have required capability: " + capability));
    }
    return UseCaseResult.success(null);
  }
}
