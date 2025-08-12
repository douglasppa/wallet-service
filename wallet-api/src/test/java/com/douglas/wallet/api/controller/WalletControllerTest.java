package com.douglas.wallet.api.controller;

import com.douglas.wallet.api.exception.GlobalExceptionHandler;
import com.douglas.wallet.core.dto.BalanceSnapshot;
import com.douglas.wallet.core.model.LedgerEntry;
import com.douglas.wallet.core.model.LedgerEntryType;
import com.douglas.wallet.core.model.Money;
import com.douglas.wallet.core.model.Wallet;
import com.douglas.wallet.core.port.WalletService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class WalletControllerTest {

    private MockMvc mvc;
    private WalletService walletService;

    @BeforeEach
    void setUp() {
        walletService = Mockito.mock(WalletService.class);
        var controller = new WalletController(walletService);

        // Configure ObjectMapper to ISO-8601 (like Spring Boot)
        ObjectMapper mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        mvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(mapper))
                .build();
    }

    @Test
    void create_wallet_returns201_andMapsResponse() throws Exception {
        UUID id = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        Instant now = Instant.parse("2025-01-01T00:00:00Z");

        // Using a reconstitution method typical in the domain to build the aggregate
        Wallet wallet = Wallet.reconstitute(
                id, ownerId, "BRL", new BigDecimal("0.00"), 0L, now, now
        );

        Mockito.when(walletService.createWallet(eq(ownerId), eq("BRL")))
                .thenReturn(wallet);

        mvc.perform(post("/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {"ownerId":"%s","currency":"BRL"}
                        """.formatted(ownerId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(id.toString())))
                .andExpect(jsonPath("$.ownerId", is(ownerId.toString())))
                .andExpect(jsonPath("$.currency", is("BRL")))
                .andExpect(jsonPath("$.balance", is(0.00)));
    }

    @Test
    void balanceAt_ok_andMapsResponse() throws Exception {
        UUID id = UUID.randomUUID();
        Instant at = Instant.parse("2025-08-11T18:08:00Z");
        Mockito.when(walletService.getBalanceAt(eq(id), eq(at)))
                .thenReturn(new BalanceSnapshot(id, new BigDecimal("12.34"), "BRL", at));

        mvc.perform(get("/wallets/{id}/balance/history", id)
                        .queryParam("at", "2025-08-11T18:08:00Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId", is(id.toString())))
                .andExpect(jsonPath("$.amount", is(12.34)))
                .andExpect(jsonPath("$.currency", is("BRL")));
    }

    @Test
    void deposit_nullMetadata_defaultsToEmptyMap_andReturnsDTO() throws Exception {
        UUID id = UUID.randomUUID();
        var money = Money.of("BRL", new BigDecimal("10.00"));
        var ledger = LedgerEntry.builder()
                .id(UUID.randomUUID())
                .walletId(id)
                .type(LedgerEntryType.DEPOSIT)
                .amount(money)
                .idempotencyKey("K1")
                .metadata(Map.of()) // service returns something valid
                .createdAt(Instant.parse("2025-01-01T00:00:00Z"))
                .build();

        ArgumentCaptor<Map<String, Object>> metaCaptor = ArgumentCaptor.forClass(Map.class);
        Mockito.when(walletService.deposit(eq(id), any(Money.class), eq("K1"), metaCaptor.capture()))
                .thenReturn(ledger);

        // Note: metadata omitted in payload on purpose
        mvc.perform(post("/wallets/{id}/deposit", id)
                        .header("Idempotency-Key", "K1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {"currency":"BRL","amount":10.00}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId", is(id.toString())))
                .andExpect(jsonPath("$.type", is("DEPOSIT")))
                .andExpect(jsonPath("$.amount", is(10.00)))
                .andExpect(jsonPath("$.currency", is("BRL")));

        // Ensure controller defaulted null metadata to empty map
        Map<String, Object> captured = metaCaptor.getValue();
        assertThat(captured).isNotNull().isEmpty();
    }

    @Test
    void withdraw_ok_andMapsResponse() throws Exception {
        UUID id = UUID.randomUUID();
        var money = Money.of("BRL", new BigDecimal("5.50"));
        var ledger = LedgerEntry.builder()
                .id(UUID.randomUUID())
                .walletId(id)
                .type(LedgerEntryType.WITHDRAWAL)
                .amount(money)
                .idempotencyKey("K2")
                .metadata(Map.of("reason", "test"))
                .createdAt(Instant.parse("2025-01-01T01:00:00Z"))
                .build();

        Mockito.when(walletService.withdraw(eq(id), any(Money.class), eq("K2"), anyMap()))
                .thenReturn(ledger);

        mvc.perform(post("/wallets/{id}/withdraw", id)
                        .header("Idempotency-Key", "K2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {"currency":"BRL","amount":5.50,"metadata":{"reason":"test"}}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId", is(id.toString())))
                .andExpect(jsonPath("$.type", is("WITHDRAWAL")))
                .andExpect(jsonPath("$.amount", is(5.50)))
                .andExpect(jsonPath("$.currency", is("BRL")));

        verify(walletService, times(1)).withdraw(eq(id), any(Money.class), eq("K2"), anyMap());
    }

    @Test
    void withdraw_nullMetadata_defaultsToEmptyMap() throws Exception {
        UUID id = UUID.randomUUID();

        var ledger = LedgerEntry.builder()
                .id(UUID.randomUUID())
                .walletId(id)
                .type(LedgerEntryType.WITHDRAWAL)
                .amount(Money.of("BRL", new BigDecimal("1.00")))
                .idempotencyKey("K-W0")
                .metadata(Map.of())
                .createdAt(Instant.parse("2025-01-01T02:00:00Z"))
                .build();

        ArgumentCaptor<Map<String, Object>> metaCaptor = ArgumentCaptor.forClass(Map.class);
        Mockito.when(walletService.withdraw(eq(id), any(Money.class), eq("K-W0"), metaCaptor.capture()))
                .thenReturn(ledger);

        mvc.perform(post("/wallets/{id}/withdraw", id)
                        .header("Idempotency-Key", "K-W0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {"currency":"BRL","amount":1.00}
                        """))
                .andExpect(status().isOk());

        assertThat(metaCaptor.getValue()).isNotNull().isEmpty();
    }

    @Test
    void currentBalance_ok_mapsResponse() throws Exception {
        var id = java.util.UUID.randomUUID();
        var at = java.time.Instant.parse("2025-01-10T00:00:00Z");
        org.mockito.Mockito.when(walletService.getCurrentBalance(org.mockito.ArgumentMatchers.eq(id)))
                .thenReturn(new com.douglas.wallet.core.dto.BalanceSnapshot(id, new java.math.BigDecimal("99.99"), "BRL", at));

        mvc.perform(get("/wallets/{id}/balance", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.walletId", is(id.toString())))
                .andExpect(jsonPath("$.amount", is(99.99)))
                .andExpect(jsonPath("$.currency", is("BRL")))
                .andExpect(jsonPath("$.at", is(at.toString())));
    }

    @Test
    void missingIdempotencyKey_returns400_onDeposit() throws Exception {
        var id = UUID.randomUUID();
        mvc.perform(post("/wallets/{id}/deposit", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {"currency":"BRL","amount":10.00,"metadata":{}}
                        """))
                .andExpect(status().isBadRequest());
    }
}
