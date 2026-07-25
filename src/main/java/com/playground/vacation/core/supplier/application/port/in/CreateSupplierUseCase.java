package com.playground.vacation.core.supplier.application.port.in;

import com.playground.vacation.shared.application.result.UseCaseResult;
import com.playground.vacation.shared.application.security.Actor;

public interface CreateSupplierUseCase {

  UseCaseResult<CreateSupplierOutput> execute(
      CreateSupplierInput input);

  record CreateSupplierInput(
      String name,
      String taxId,
      String email,
      Actor actor) {
    public CreateSupplierInput(String name, String taxId, String email) {
      this(name, taxId, email, com.playground.vacation.shared.application.security.SystemActor.BOOTSTRAP);
    }
  }
}
