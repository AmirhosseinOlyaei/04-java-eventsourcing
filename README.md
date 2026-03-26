# Java Event Sourcing + CQRS

**Feature:** End-to-end event-sourced bank account with full CQRS — open, deposit, withdraw, close, and replay the entire history from events.

## Stack

- Java 21 (sealed interfaces, records, pattern-matching `switch`, `--enable-preview`)
- Spring Boot 3.4 (Web, Data JPA, Validation)
- H2 in-memory (WAL; swap for Postgres in prod)
- Jackson Polymorphic serialisation for event store
- Maven

## Architecture

```
domain/
  AccountEvent.java   ← sealed interface + 4 record variants (polymorphic JSON)
  Account.java        ← aggregate root: open/deposit/withdraw/close + reconstitute()
repository/
  EventStoreRepository.java ← append-only event store (optimistic locking via
                               uniqueConstraint on aggregate_id + sequence_number)
service/
  AccountCommandService.java ← write side: load → mutate → append uncommitted events
  AccountQueryService.java   ← read side: load → reconstitute → return view/history
controller/
  AccountController.java     ← REST facade with inline request/response records
```

## CQRS + Event Sourcing flow

```
POST /api/accounts
  → CommandService.openAccount()
    → Account.open() → raises AccountOpened event
    → EventStore.append(id, version=0, [AccountOpened])

GET /api/accounts/{id}
  → QueryService.getAccount()
    → EventStore.loadEvents(id)  ← all events in sequence order
    → Account.reconstitute(events) ← replays apply() switch on each event
    → returns current balance/status

GET /api/accounts/{id}/events
  → full audit trail, immutable history
```

## Run

```bash
mvn spring-boot:run
# Open http://localhost:8080/h2-console  (url: jdbc:h2:mem:eventstore)
```

## Example walkthrough

```bash
# Open an account
curl -X POST http://localhost:8080/api/accounts \
  -H "Content-Type: application/json" \
  -d '{"ownerName":"Alice","initialBalance":500.00}'

# Deposit
curl -X POST http://localhost:8080/api/accounts/{id}/deposits \
  -H "Content-Type: application/json" \
  -d '{"amount":250.00,"description":"Salary"}'

# Withdraw
curl -X POST http://localhost:8080/api/accounts/{id}/withdrawals \
  -H "Content-Type: application/json" \
  -d '{"amount":100.00,"description":"Rent"}'

# Full event history (audit log)
curl http://localhost:8080/api/accounts/{id}/events

# Close
curl -X DELETE "http://localhost:8080/api/accounts/{id}?reason=Switching+banks"
```

## Key design decisions

- **Sealed interface + records** — events are exhaustive, immutable, serialisable
- **Pattern-matching switch** — `apply()` is compiler-checked; adding a new event type forces handling everywhere
- **Optimistic locking** — DB unique constraint on `(aggregate_id, sequence_number)` prevents double-write under concurrent load
- **Separation of concerns** — domain aggregate has zero Spring dependencies; pure Java 21
