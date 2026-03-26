package com.demo.eventsourcing.service;

import com.demo.eventsourcing.domain.Account;
import com.demo.eventsourcing.domain.AccountEvent;
import com.demo.eventsourcing.repository.EventStoreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class AccountQueryService {

    private final EventStoreRepository eventStore;

    public AccountQueryService(EventStoreRepository eventStore) {
        this.eventStore = eventStore;
    }

    public Account getAccount(UUID accountId) {
        var events = eventStore.loadEvents(accountId);
        if (events.isEmpty())
            throw new IllegalArgumentException("Account not found: " + accountId);
        return Account.reconstitute(events);
    }

    public List<AccountEvent> getHistory(UUID accountId) {
        var events = eventStore.loadEvents(accountId);
        if (events.isEmpty())
            throw new IllegalArgumentException("Account not found: " + accountId);
        return events;
    }

    public List<UUID> listAllAccountIds() {
        return eventStore.listAggregateIds();
    }
}
