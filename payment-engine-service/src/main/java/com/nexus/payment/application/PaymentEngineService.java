package com.nexus.payment.application;

import com.nexus.events.OrderCreatedEvent;
import com.nexus.events.PaymentProcessedEvent;
import com.nexus.payment.domain.Payment;
import com.nexus.payment.domain.PaymentRepository;
import com.nexus.payment.domain.PaymentStatus;
import com.nexus.payment.infrastructure.messaging.RabbitMQConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;

@Service
public class PaymentEngineService {

    private static final Logger log = LoggerFactory.getLogger(PaymentEngineService.class);
    private static final BigDecimal MAX_AUTO_APPROVE_AMOUNT = new BigDecimal("1000.00");

    private final PaymentRepository paymentRepository;
    private final StringRedisTemplate redisTemplate;
    private final RabbitTemplate rabbitTemplate;

    public PaymentEngineService(PaymentRepository paymentRepository,
                                StringRedisTemplate redisTemplate,
                                RabbitTemplate rabbitTemplate) {
        this.paymentRepository = paymentRepository;
        this.redisTemplate = redisTemplate;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Transactional
    @RabbitListener(queues = RabbitMQConfig.ORDER_CREATED_QUEUE)
    public void processOrderPayment(OrderCreatedEvent event) {
        String redisKey = "payment:idempotency:" + event.idempotencyKey();

        // 1. Escudo de Idempotencia en Redis (operación atómica SETNX con expiración de 24h)
        Boolean isFirstTime = redisTemplate.opsForValue()
                .setIfAbsent(redisKey, event.orderId().toString(), Duration.ofHours(24));

        if (Boolean.FALSE.equals(isFirstTime)) {
            log.warn("Pago duplicado bloqueado por Redis para Idempotency-Key: {}", event.idempotencyKey());
            return;
        }
        try {
            log.info("Procesando cobro de {} {} para la orden {}", event.amount(), event.currency(), event.orderId());

            // 2. Regla de negocio simulada: montos > 1000 se rechazan
            boolean isApproved = event.amount().compareTo(MAX_AUTO_APPROVE_AMOUNT) <= 0;
            PaymentStatus status = isApproved ? PaymentStatus.APPROVED : PaymentStatus.REJECTED;
            String reason = isApproved ? "Transacción aprobada exitosamente" : "Fondos insuficientes (supera límite de 1000.00)";

            // 3. Guardar recibo en PostgreSQL (esquema payments)
            Payment payment = new Payment(
                    event.orderId(),
                    event.customerId(),
                    event.amount(),
                    event.currency(),
                    event.idempotencyKey(),
                    status,
                    reason
            );
            Payment savedPayment = paymentRepository.save(payment);

            // 4. Notificar resultado a RabbitMQ
            PaymentProcessedEvent responseEvent = new PaymentProcessedEvent(
                    savedPayment.getId(),
                    savedPayment.getOrderId(),
                    savedPayment.getStatus().name(),
                    savedPayment.getFailureReason(),
                    savedPayment.getProcessedAt()
            );

            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE_NAME,
                    RabbitMQConfig.PAYMENT_PROCESSED_ROUTING_KEY,
                    responseEvent
            );
            log.info("Pago {} finalizado con estado {} y evento enviado a RabbitMQ", savedPayment.getId(), status);
        } catch (Exception ex) {
            redisTemplate.delete(redisKey);
            throw ex;
        }
    }

    public Payment getPaymentByOrderId(UUID orderId) {
        return paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Pago no encontrado para orden: " + orderId));
    }
}
