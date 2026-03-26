package com.demo.eventsourcing.repository;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "event_store",
       uniqueConstraints = @UniqueConstraint(columnNames = {"aggregate_id", "sequence_number"}),
       indexes = @Index(name = "idx_aggregate_id", columnList = "aggregate_id"))
public class StoredEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "aggregate_id", nullable = false, columnDefinition = "UUID")
    private UUID aggregateId;

    @Column(name = "sequence_number", nullable = false)
    private long sequenceNumber;

    @Column(name = "event_type", nullable = false, length = 64)
    private String eventType;

    @Column(name = "payload", nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected StoredEvent() {}

    public StoredEvent(UUID aggregateId, long sequenceNumber, String eventType,
                       String payload, Instant occurredAt) {
        this.aggregateId     = aggregateId;
        this.sequenceNumber  = sequenceNumber;
        this.eventType       = eventType;
        this.payload         = payload;
        this.occurredAt      = occurredAt;
    }

    public Long    getId()             { return id; }
    public String  getPayload()        { return payload; }
}
