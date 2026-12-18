package com.nexus.audit.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;
import java.util.Map;

@Document(collection = "audit_events")
public class AuditLogDocument {

    @Id
    private String id;
    private String eventType;
    private String referenceId;
    private Map<String, Object> payload;
    private Instant recordedAt;

    public AuditLogDocument(String eventType, String referenceId, Map<String, Object> payload) {
        this.eventType = eventType;
        this.referenceId = referenceId;
        this.payload = payload;
        this.recordedAt = Instant.now();
    }

    public String getId() { return id; }
    public String getEventType() { return eventType; }
    public String getReferenceId() { return referenceId; }
    public Map<String, Object> getPayload() { return payload; }
    public Instant getRecordedAt() { return recordedAt; }
}
