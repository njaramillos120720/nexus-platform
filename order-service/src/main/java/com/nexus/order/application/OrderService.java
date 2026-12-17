package com.nexus.order.application;

import com.nexus.events.OrderCreatedEvent;
import com.nexus.events.PaymentProcessedEvent;
import com.nexus.order.domain.Order;
import com.nexus.order.domain.OrderRepository;
import com.nexus.order.infrastructure.messaging.RabbitMQConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private final OrderRepository orderRepository;
    private final RabbitTemplate rabbitTemplate;

    public OrderService(OrderRepository orderRepository, RabbitTemplate rabbitTemplate) {
        this.orderRepository = orderRepository;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Transactional
    public Order createOrder(String customerId, BigDecimal amount, String currency, String idempotencyKey) {
        // Si el cliente reintenta exactamente la misma petición, devolvemos la orden ya creada
        return orderRepository.findByIdempotencyKey(idempotencyKey)
                .orElseGet(() -> {
                    Order savedOrder = orderRepository.save(new Order(customerId, amount, currency, idempotencyKey));

                    OrderCreatedEvent event = new OrderCreatedEvent(
                            savedOrder.getId(),
                            savedOrder.getCustomerId(),
                            savedOrder.getAmount(),
                            savedOrder.getCurrency(),
                            savedOrder.getIdempotencyKey(),
                            savedOrder.getCreatedAt()
                    );

                    rabbitTemplate.convertAndSend(
                            RabbitMQConfig.EXCHANGE_NAME,
                            RabbitMQConfig.ORDER_CREATED_ROUTING_KEY,
                            event
                    );
                    log.info("Orden {} creada y evento enviado a RabbitMQ", savedOrder.getId());
                    return savedOrder;
                });
    }

    @Transactional
    @RabbitListener(queues = RabbitMQConfig.PAYMENT_PROCESSED_QUEUE)
    public void handlePaymentProcessed(PaymentProcessedEvent event) {
        log.info("Respuesta de pago recibida para orden {}: {}", event.orderId(), event.status());
        orderRepository.findById(event.orderId()).ifPresent(order -> {
            if ("APPROVED".equalsIgnoreCase(event.status())) {
                order.markAsPaid();
            } else {
                order.markAsFailed();
            }
            orderRepository.save(order);
        });
    }

    public Order getOrder(UUID id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Orden no encontrada: " + id));
    }
}
