package com.playground.vacation.core.supplier.application.port.in;

import java.util.UUID;
import com.playground.vacation.shared.application.result.UseCaseResult;

public interface GetSupplierUseCase {
  UseCaseResult<CreateSupplierOutput> byId(UUID id);

  UseCaseResult<CreateSupplierOutput> byTaxId(String taxId);
}
