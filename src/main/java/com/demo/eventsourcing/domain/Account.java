package com.demo.eventsourcing.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class Account {

    public enum Status { OPEN, CLOSED }

    private final UUID            id;
    private       String          ownerName;
    private       BigDecimal      balance;
    private       Status          status;
    private       long            version;
    private final List<AccountEvent> uncommittedEvents = new ArrayList<>();

    private Account(UUID id) {
        this.id      = id;
        this.balance = BigDecimal.ZERO;
        this.version = 0;
    }

    public static Account open(UUID id, String ownerName, BigDecimal initialBalance) {
        if (initialBalance.compareTo(BigDecimal.ZERO) < 0)
            throw new IllegalArgumentException("Initial balance cannot be negative");

        var account = new Account(id);
        account.applyNew(new AccountEvent.AccountOpened(
            id, 1L, Instant.now(), ownerName, initialBalance));
        return account;
    }

    public static Account reconstitute(List<AccountEvent> events) {
        if (events.isEmpty()) throw new IllegalArgumentException("No events to reconstitute from");
        var account = new Account(events.getFirst().aggregateId());
        events.forEach(account::applyExisting);
        return account;
    }

    public void deposit(BigDecimal amount, String description) {
        requireOpen();
        if (amount.compareTo(BigDecimal.ZERO) <= 0)
            throw new IllegalArgumentException("Deposit amount must be positive");
        applyNew(new AccountEvent.MoneyDeposited(id, version + 1, Instant.now(), amount, description));
    }

    public void withdraw(BigDecimal amount, String description) {
        requireOpen();
        if (amount.compareTo(BigDecimal.ZERO) <= 0)
            throw new IllegalArgumentException("Withdrawal amount must be positive");
        if (balance.compareTo(amount) < 0)
            throw new IllegalStateException("Insufficient funds: balance=" + balance + ", requested=" + amount);
        applyNew(new AccountEvent.MoneyWithdrawn(id, version + 1, Instant.now(), amount, description));
    }

    public void close(String reason) {
        requireOpen();
        applyNew(new AccountEvent.AccountClosed(id, version + 1, Instant.now(), reason));
    }

    public List<AccountEvent> drainUncommittedEvents() {
        var copy = List.copyOf(uncommittedEvents);
        uncommittedEvents.clear();
        return copy;
    }

    public UUID          id()        { return id; }
    public String        ownerName() { return ownerName; }
    public BigDecimal    balance()   { return balance; }
    public Status        status()    { return status; }
    public long          version()   { return version; }

    private void applyNew(AccountEvent event) {
        apply(event);
        uncommittedEvents.add(event);
    }

    private void applyExisting(AccountEvent event) {
        apply(event);
    }

    private void apply(AccountEvent event) {
        version = event.sequenceNumber();
        switch (event) {
            case AccountEvent.AccountOpened e -> {
                ownerName = e.ownerName();
                balance   = e.initialBalance();
                status    = Status.OPEN;
            }
            case AccountEvent.MoneyDeposited e  -> balance = balance.add(e.amount());
            case AccountEvent.MoneyWithdrawn e  -> balance = balance.subtract(e.amount());
            case AccountEvent.AccountClosed  e  -> status  = Status.CLOSED;
        }
    }

    private void requireOpen() {
        if (status != Status.OPEN)
            throw new IllegalStateException("Account " + id + " is not open");
    }
}
