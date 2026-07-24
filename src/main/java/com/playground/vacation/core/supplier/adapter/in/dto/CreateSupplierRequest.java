package com.playground.vacation.core.supplier.adapter.in.dto;

public record CreateSupplierRequest(
    String name,
    String taxId,
    String email) {
}