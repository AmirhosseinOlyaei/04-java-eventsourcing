package com.demo.eventsourcing.service;

import com.demo.eventsourcing.domain.Account;
import com.demo.eventsourcing.repository.EventStoreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@Transactional
public class AccountCommandService {

    private final EventStoreRepository eventStore;

    public AccountCommandService(EventStoreRepository eventStore) {
        this.eventStore = eventStore;
    }

    public UUID openAccount(String ownerName, BigDecimal initialBalance) {
        var id      = UUID.randomUUID();
        var account = Account.open(id, ownerName, initialBalance);
        var events  = account.drainUncommittedEvents();
        eventStore.append(id, 0L, events);
        return id;
    }

    public void deposit(UUID accountId, BigDecimal amount, String description) {
        var account = load(accountId);
        account.deposit(amount, description);
        var events = account.drainUncommittedEvents();
        eventStore.append(accountId, account.version() - events.size(), events);
    }

    public void withdraw(UUID accountId, BigDecimal amount, String description) {
        var account = load(accountId);
        account.withdraw(amount, description);
        var events = account.drainUncommittedEvents();
        eventStore.append(accountId, account.version() - events.size(), events);
    }

    public void closeAccount(UUID accountId, String reason) {
        var account = load(accountId);
        account.close(reason);
        var events = account.drainUncommittedEvents();
        eventStore.append(accountId, account.version() - events.size(), events);
    }

    private Account load(UUID accountId) {
        var events = eventStore.loadEvents(accountId);
        if (events.isEmpty())
            throw new IllegalArgumentException("Account not found: " + accountId);
        return Account.reconstitute(events);
    }
}
