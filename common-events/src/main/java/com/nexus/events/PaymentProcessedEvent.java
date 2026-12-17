package com.nexus.events;

import java.time.Instant;
import java.util.UUID;

public record PaymentProcessedEvent(
        UUID paymentId,
        UUID orderId,
        String status, // APPROVED o REJECTED
        String reason,
        Instant processedAt
) {}
