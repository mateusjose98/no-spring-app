package com.playground.vacation.core.inventory.adapter.in.dto;

import java.util.UUID;

public record RegisterStockExitRequest(UUID productId, UUID userId, long quantity, String reason) { }
