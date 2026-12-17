package com.nexus.supplier.domain.model;

import java.math.BigDecimal;

public record SupplierStock(
        String sku,
        String productName,
        int availableQuantity,
        BigDecimal unitCost,
        String source // "SOAP_LIVE" o "FALLBACK_CACHE"
) {}
