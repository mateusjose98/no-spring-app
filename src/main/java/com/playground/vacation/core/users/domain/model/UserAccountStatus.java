package com.playground.vacation.core.users.domain.model;

public enum UserAccountStatus {
  ACTIVE,
  LOCKED,
  DISABLED;

  public boolean isActive() {
    return this == ACTIVE;
  }
}
