package com.playground.vacation.core.users.application.port.in;

import com.playground.vacation.shared.application.result.UseCaseResult;
import com.playground.vacation.core.users.domain.model.UserPermission;

import java.util.Set;

public interface CreateUserUseCase {

    UseCaseResult<CreateUserOutput> execute(CreateUserInput command);

  record CreateUserInput(
      String name,
      String email,
      Set<UserPermission> permissions) {

    public CreateUserInput(String name, String email) {
      this(name, email, Set.of());
    }
  }
}
