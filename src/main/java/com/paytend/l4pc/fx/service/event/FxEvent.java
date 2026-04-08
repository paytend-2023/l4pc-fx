package com.paytend.l4pc.fx.service.event;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Base FX domain event envelope — aligned with spec event contract.
 */
public abstract class FxEvent {

    private final String eventName;
    private final String eventId;
    private final int eventVersion;
    private final OffsetDateTime occurredAt;
    private final String producer;
    private final String traceId;
    private final String idempotencyKey;
    private final String partitionKey;

    protected FxEvent(String eventName, String traceId, String partitionKey) {
        this.eventName = eventName;
        this.eventId = "evt_" + UUID.randomUUID();
        this.eventVersion = 1;
        this.occurredAt = OffsetDateTime.now();
        this.producer = "L4PC-FX";
        this.traceId = traceId;
        this.idempotencyKey = this.eventId;
        this.partitionKey = partitionKey;
    }

    /** Backward-compatible constructor — partitionKey defaults to null */
    protected FxEvent(String eventName, String traceId) {
        this(eventName, traceId, null);
    }

    public String getEventName() { return eventName; }
    public String getEventId() { return eventId; }
    public int getEventVersion() { return eventVersion; }
    public OffsetDateTime getOccurredAt() { return occurredAt; }
    public String getProducer() { return producer; }
    public String getTraceId() { return traceId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getPartitionKey() { return partitionKey; }
}
