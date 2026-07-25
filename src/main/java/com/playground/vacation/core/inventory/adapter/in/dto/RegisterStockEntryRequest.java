package com.playground.vacation.core.inventory.adapter.in.dto;

import java.util.UUID;

public record RegisterStockEntryRequest(
    UUID productId,
    UUID userId,
    long quantity,
    String reason) {
}
