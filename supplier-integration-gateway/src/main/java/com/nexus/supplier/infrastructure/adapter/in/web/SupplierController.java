package com.nexus.supplier.infrastructure.adapter.in.web;

import com.nexus.supplier.application.service.SupplierStockService;
import com.nexus.supplier.domain.model.SupplierStock;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {

    private final SupplierStockService supplierStockService;

    public SupplierController(SupplierStockService supplierStockService) {
        this.supplierStockService = supplierStockService;
    }

    @GetMapping("/stock/{sku}")
    public ResponseEntity<SupplierStock> checkStock(@PathVariable String sku) {
        return ResponseEntity.ok(supplierStockService.getProductAvailability(sku));
    }
}
