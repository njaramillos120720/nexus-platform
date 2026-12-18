package com.nexus.audit.infrastructure.messaging;

import com.nexus.audit.domain.AuditLogDocument;
import com.nexus.audit.domain.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

@Component
public class AuditEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(AuditEventConsumer.class);
    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    public AuditEventConsumer(AuditLogRepository auditLogRepository, ObjectMapper objectMapper) {
        this.auditLogRepository = auditLogRepository;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = AuditRabbitConfig.AUDIT_QUEUE)
    public void consumeAnyEvent(Message message) {
        try {
            String routingKey = message.getMessageProperties().getReceivedRoutingKey();
            Map<String, Object> payload = objectMapper.readValue(
                    message.getBody(),
                    new TypeReference<Map<String, Object>>() {}
            );

            String referenceId = String.valueOf(payload.getOrDefault("orderId", "UNKNOWN"));
            AuditLogDocument doc = new AuditLogDocument(routingKey, referenceId, payload);
            auditLogRepository.save(doc);

            log.info("[MongoDB Audit] Evento '{}' registrado para referencia {}", routingKey, referenceId);
        } catch (Exception e) {
            log.error("Error guardando evento de auditoría en MongoDB", e);
        }
    }
}
