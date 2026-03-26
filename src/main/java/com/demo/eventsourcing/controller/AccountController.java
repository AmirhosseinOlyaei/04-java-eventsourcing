package com.demo.eventsourcing.controller;

import com.demo.eventsourcing.domain.Account;
import com.demo.eventsourcing.domain.AccountEvent;
import com.demo.eventsourcing.service.AccountCommandService;
import com.demo.eventsourcing.service.AccountQueryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountCommandService commands;
    private final AccountQueryService   queries;

    public AccountController(AccountCommandService commands, AccountQueryService queries) {
        this.commands = commands;
        this.queries  = queries;
    }

    @PostMapping
    public ResponseEntity<IdResponse> openAccount(@Valid @RequestBody OpenAccountRequest req) {
        UUID id = commands.openAccount(req.ownerName(), req.initialBalance());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}").buildAndExpand(id).toUri();
        return ResponseEntity.created(location).body(new IdResponse(id));
    }

    @GetMapping
    public ResponseEntity<List<UUID>> listAccounts() {
        return ResponseEntity.ok(queries.listAllAccountIds());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountView> getAccount(@PathVariable UUID id) {
        Account account = queries.getAccount(id);
        return ResponseEntity.ok(AccountView.from(account));
    }

    @GetMapping("/{id}/events")
    public ResponseEntity<List<AccountEvent>> getHistory(@PathVariable UUID id) {
        return ResponseEntity.ok(queries.getHistory(id));
    }

    @PostMapping("/{id}/deposits")
    public ResponseEntity<Void> deposit(@PathVariable UUID id,
                                        @Valid @RequestBody TransactionRequest req) {
        commands.deposit(id, req.amount(), req.description());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/withdrawals")
    public ResponseEntity<Void> withdraw(@PathVariable UUID id,
                                         @Valid @RequestBody TransactionRequest req) {
        commands.withdraw(id, req.amount(), req.description());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> closeAccount(@PathVariable UUID id,
                                             @RequestParam(defaultValue = "Customer request") String reason) {
        commands.closeAccount(id, reason);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(IllegalArgumentException ex) {
        return ResponseEntity.status(404).body(new ErrorResponse(ex.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleConflict(IllegalStateException ex) {
        return ResponseEntity.status(409).body(new ErrorResponse(ex.getMessage()));
    }

    record OpenAccountRequest(
        @NotBlank @Size(min = 2, max = 100) String ownerName,
        @NotNull @DecimalMin("0.00") BigDecimal initialBalance
    ) {}

    record TransactionRequest(
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        @NotBlank String description
    ) {}

    record AccountView(
        UUID        id,
        String      ownerName,
        BigDecimal  balance,
        String      status,
        long        version,
        Instant     asOf
    ) {
        static AccountView from(Account a) {
            return new AccountView(a.id(), a.ownerName(), a.balance(),
                a.status().name(), a.version(), Instant.now());
        }
    }

    record IdResponse(UUID id) {}
    record ErrorResponse(String message) {}
}
