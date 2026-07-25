package com.playground.vacation.core.inventory.adapter.out;

import java.util.Objects;
import java.util.function.Function;

import org.jdbi.v3.core.Jdbi;
import org.jdbi.v3.core.HandleCallback;

import com.playground.vacation.core.inventory.application.port.out.InventoryTransaction;
import com.playground.vacation.core.inventory.application.port.out.InventoryUnitOfWork;

public final class JdbiInventoryUnitOfWork
    implements InventoryUnitOfWork {

  private final Jdbi jdbi;

  public JdbiInventoryUnitOfWork(Jdbi jdbi) {
    this.jdbi = Objects.requireNonNull(
        jdbi,
        "Jdbi is required");
  }

  @Override
  public <T> T execute(
      Function<InventoryTransaction, T> work) {

    Objects.requireNonNull(
        work,
        "Inventory transaction work is required");

    HandleCallback<T, RuntimeException> callback = handle -> work.apply(
        new JdbiInventoryTransaction(handle));

    return jdbi.inTransaction(callback);
  }
}