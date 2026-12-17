package com.nexus.supplier.application.service;

import com.nexus.supplier.domain.model.SupplierStock;
import com.nexus.supplier.domain.port.out.SupplierCatalogPort;
import org.springframework.stereotype.Service;

@Service
public class SupplierStockService {

    private final SupplierCatalogPort supplierCatalogPort;

    public SupplierStockService(SupplierCatalogPort supplierCatalogPort) {
        this.supplierCatalogPort = supplierCatalogPort;
    }

    public SupplierStock getProductAvailability(String sku) {
        return supplierCatalogPort.fetchStockBySku(sku.toUpperCase());
    }
}
