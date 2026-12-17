package com.nexus.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderCreatedEvent(
        UUID orderId,
        String customerId,
        BigDecimal amount,
        String currency,
        String idempotencyKey,
        Instant createdAt
) {}
