package com.demo.eventsourcing.domain;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "eventType")
@JsonSubTypes({
    @JsonSubTypes.Type(value = AccountEvent.AccountOpened.class,    name = "ACCOUNT_OPENED"),
    @JsonSubTypes.Type(value = AccountEvent.MoneyDeposited.class,   name = "MONEY_DEPOSITED"),
    @JsonSubTypes.Type(value = AccountEvent.MoneyWithdrawn.class,   name = "MONEY_WITHDRAWN"),
    @JsonSubTypes.Type(value = AccountEvent.AccountClosed.class,    name = "ACCOUNT_CLOSED"),
})
public sealed interface AccountEvent permits
    AccountEvent.AccountOpened,
    AccountEvent.MoneyDeposited,
    AccountEvent.MoneyWithdrawn,
    AccountEvent.AccountClosed
{
    UUID    aggregateId();
    long    sequenceNumber();
    Instant occurredAt();
    String  eventType();

    record AccountOpened(
        UUID       aggregateId,
        long       sequenceNumber,
        Instant    occurredAt,
        String     ownerName,
        BigDecimal initialBalance
    ) implements AccountEvent {
        public String eventType() { return "ACCOUNT_OPENED"; }
    }

    record MoneyDeposited(
        UUID       aggregateId,
        long       sequenceNumber,
        Instant    occurredAt,
        BigDecimal amount,
        String     description
    ) implements AccountEvent {
        public String eventType() { return "MONEY_DEPOSITED"; }
    }

    record MoneyWithdrawn(
        UUID       aggregateId,
        long       sequenceNumber,
        Instant    occurredAt,
        BigDecimal amount,
        String     description
    ) implements AccountEvent {
        public String eventType() { return "MONEY_WITHDRAWN"; }
    }

    record AccountClosed(
        UUID    aggregateId,
        long    sequenceNumber,
        Instant occurredAt,
        String  reason
    ) implements AccountEvent {
        public String eventType() { return "ACCOUNT_CLOSED"; }
    }
}
