package com.playground.vacation.core.users.application.port.in;

import com.playground.vacation.shared.application.result.UseCaseResult;
import com.playground.vacation.core.users.domain.model.UserPermission;

import java.util.Set;
import java.util.UUID;

public interface CreateUserUseCase {

  UseCaseResult<CreateUserOutput> execute(CreateUserInput command);

  record CreateUserInput(
      String name,
      String email,
      String password,
      Set<UserPermission> permissions,
      UUID callerId) {

    /** Convenience constructor for system / bootstrap calls (no caller check). */
    public CreateUserInput(
        String name,
        String email,
        String password,
        Set<UserPermission> permissions) {
      this(name, email, password, permissions, null);
    }
  }
}
