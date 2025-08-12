package com.douglas.wallet.api.controller;

import com.douglas.wallet.api.dto.*;
import com.douglas.wallet.api.mapper.ApiMappers;
import com.douglas.wallet.core.port.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Tag(name = "Wallets", description = "Create wallets and manage balances, deposits and withdrawals")
@RestController
@RequestMapping("/wallets")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @Operation(
            summary = "Create a wallet",
            description = "Creates a new wallet for the given owner and currency."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Wallet created",
                    content = @Content(schema = @Schema(implementation = WalletResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request body",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflict (unique owner or other constraint)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Business rule violation",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping
    public ResponseEntity<WalletResponse> create(@Valid @RequestBody CreateWalletRequest request) {
        var wallet = walletService.createWallet(request.ownerId(), request.currency());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiMappers.toWalletResponse(wallet));
    }

    @Operation(
            summary = "Get current balance",
            description = "Returns the current balance for a wallet."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Current balance",
                    content = @Content(schema = @Schema(implementation = BalanceResponse.class))),
            @ApiResponse(responseCode = "404", description = "Wallet not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{id}/balance")
    public ResponseEntity<BalanceResponse> currentBalance(@PathVariable("id") UUID id) {
        var snapshot = walletService.getCurrentBalance(id);
        return ResponseEntity.ok(ApiMappers.toBalanceResponse(snapshot));
    }

    @Operation(
            summary = "Get historical balance",
            description = "Returns the wallet balance at a specific point in time."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historical balance",
                    content = @Content(schema = @Schema(implementation = BalanceResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid 'at' timestamp",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Wallet not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{id}/balance/history")
    public ResponseEntity<BalanceResponse> balanceAt(
            @PathVariable("id") UUID id,
            @Parameter(description = "ISO-8601 timestamp (e.g. 2025-08-11T18:08:00Z)")
            @RequestParam("at") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant at
    ) {
        var snapshot = walletService.getBalanceAt(id, at);
        return ResponseEntity.ok(ApiMappers.toBalanceResponse(snapshot));
    }

    @Operation(
            summary = "Deposit funds",
            description = "Deposits money into the wallet. This operation is idempotent by Idempotency-Key."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Deposit recorded",
                    content = @Content(schema = @Schema(implementation = LedgerEntryResponse.class))),
            @ApiResponse(responseCode = "400", description = "Missing/invalid Idempotency-Key or request body",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Wallet not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflict (idempotency/constraint)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Business rule violation (e.g., currency mismatch)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/{id}/deposit")
    public ResponseEntity<LedgerEntryResponse> deposit(
            @PathVariable("id") UUID id,
            @Parameter(
                    name = "Idempotency-Key",
                    in = ParameterIn.HEADER,
                    required = true,
                    description = "A unique key for this operation to guarantee idempotency",
                    example = "550e8400-e29b-41d4-a716-446655440000"
            )
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody AmountRequest request
    ) {
        var money = ApiMappers.toMoney(request.currency(), request.amount());
        var meta = request.metadata() == null ? Map.<String,Object>of() : request.metadata();
        var entry = walletService.deposit(id, money, idempotencyKey, meta);
        return ResponseEntity.ok(ApiMappers.toLedgerEntryResponse(entry));
    }

    @Operation(
            summary = "Withdraw funds",
            description = "Withdraws money from the wallet. This operation is idempotent by Idempotency-Key."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Withdrawal recorded",
                    content = @Content(schema = @Schema(implementation = LedgerEntryResponse.class))),
            @ApiResponse(responseCode = "400", description = "Missing/invalid Idempotency-Key or request body",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Wallet not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflict (idempotency/constraint)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Business rule violation (e.g., insufficient funds, currency mismatch)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/{id}/withdraw")
    public ResponseEntity<LedgerEntryResponse> withdraw(
            @PathVariable("id") UUID id,
            @Parameter(
                    name = "Idempotency-Key",
                    in = ParameterIn.HEADER,
                    required = true,
                    description = "A unique key for this operation to guarantee idempotency",
                    example = "550e8400-e29b-41d4-a716-446655440000"
            )
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody AmountRequest request
    ) {
        var money = ApiMappers.toMoney(request.currency(), request.amount());
        var meta = request.metadata() == null ? Map.<String,Object>of() : request.metadata();
        var entry = walletService.withdraw(id, money, idempotencyKey, meta);
        return ResponseEntity.ok(ApiMappers.toLedgerEntryResponse(entry));
    }
}
