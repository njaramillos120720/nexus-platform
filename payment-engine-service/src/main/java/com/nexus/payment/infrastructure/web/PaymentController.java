package com.nexus.payment.infrastructure.web;

import com.nexus.payment.application.PaymentEngineService;
import com.nexus.payment.domain.Payment;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentEngineService paymentEngineService;

    public PaymentController(PaymentEngineService paymentEngineService) {
        this.paymentEngineService = paymentEngineService;
    }

    @GetMapping("/order/{orderId}")
    public ResponseEntity<Payment> getPaymentByOrder(@PathVariable UUID orderId) {
        return ResponseEntity.ok(paymentEngineService.getPaymentByOrderId(orderId));
    }
}
