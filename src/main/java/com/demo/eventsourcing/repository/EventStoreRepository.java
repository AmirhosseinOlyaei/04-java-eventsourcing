package com.demo.eventsourcing.repository;

import com.demo.eventsourcing.domain.AccountEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.persistence.*;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
@Transactional
public class EventStoreRepository {

    private final EntityManager em;
    private final ObjectMapper  mapper;

    public EventStoreRepository(EntityManager em) {
        this.em     = em;
        this.mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule());
    }

    public void append(UUID aggregateId, long expectedVersion, List<AccountEvent> events) {
        long currentVersion = currentVersion(aggregateId);
        if (currentVersion != expectedVersion) {
            throw new OptimisticLockException(
                "Concurrency conflict on aggregate " + aggregateId +
                ": expected version " + expectedVersion + " but found " + currentVersion);
        }
        for (AccountEvent event : events) {
            try {
                String payload = mapper.writeValueAsString(event);
                em.persist(new StoredEvent(
                    aggregateId,
                    event.sequenceNumber(),
                    event.eventType(),
                    payload,
                    event.occurredAt()
                ));
            } catch (JsonProcessingException e) {
                throw new RuntimeException("Failed to serialise event", e);
            }
        }
    }

    @Transactional(readOnly = true)
    public List<AccountEvent> loadEvents(UUID aggregateId) {
        return em.createQuery(
                "SELECT e FROM StoredEvent e WHERE e.aggregateId = :id ORDER BY e.sequenceNumber ASC",
                StoredEvent.class)
            .setParameter("id", aggregateId)
            .getResultList()
            .stream()
            .map(this::deserialise)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<UUID> listAggregateIds() {
        return em.createQuery(
                "SELECT DISTINCT e.aggregateId FROM StoredEvent e ORDER BY MIN(e.occurredAt) DESC",
                UUID.class)
            .getResultList();
    }

    private long currentVersion(UUID aggregateId) {
        Long max = em.createQuery(
                "SELECT MAX(e.sequenceNumber) FROM StoredEvent e WHERE e.aggregateId = :id",
                Long.class)
            .setParameter("id", aggregateId)
            .getSingleResult();
        return max == null ? 0L : max;
    }

    private AccountEvent deserialise(StoredEvent stored) {
        try {
            return mapper.readValue(stored.getPayload(), AccountEvent.class);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to deserialise event id=" + stored.getId(), e);
        }
    }

    @Entity
    @Table(name = "event_store",
           uniqueConstraints = @UniqueConstraint(columnNames = {"aggregate_id", "sequence_number"}),
           indexes = @Index(name = "idx_aggregate_id", columnList = "aggregate_id"))
    public static class StoredEvent {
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
}
