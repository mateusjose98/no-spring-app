package com.playground.vacation.core.supplier.application.port.in;

import com.playground.vacation.shared.application.result.UseCaseResult;

public interface CreateSupplierUseCase {

  UseCaseResult<CreateSupplierOutput> execute(
      CreateSupplierInput input);

  record CreateSupplierInput(
      String name,
      String taxId,
      String email) {
  }
}
