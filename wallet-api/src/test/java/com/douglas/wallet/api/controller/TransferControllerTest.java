package com.douglas.wallet.api.controller;

import com.douglas.wallet.api.exception.GlobalExceptionHandler;
import com.douglas.wallet.core.dto.TransferResult;
import com.douglas.wallet.core.model.Money;
import com.douglas.wallet.core.port.TransferService;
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
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TransferControllerTest {

    private MockMvc mvc;
    private TransferService transferService;

    @BeforeEach
    void setUp() {
        transferService = Mockito.mock(TransferService.class);
        var controller = new TransferController(transferService);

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
    void transfer_ok_andMapsResponse() throws Exception {
        var corr = UUID.randomUUID();
        var fromLe = UUID.randomUUID();
        var toLe = UUID.randomUUID();

        Mockito.when(transferService.transfer(any(), any(), any(Money.class), anyString(), anyMap()))
                .thenReturn(new TransferResult(corr, fromLe, toLe, new BigDecimal("70.00"), new BigDecimal("30.00"), "BRL"));

        mvc.perform(post("/transfers")
                        .header("Idempotency-Key", "K1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {"fromWalletId":"00000000-0000-0000-0000-000000000001",
                         "toWalletId":"00000000-0000-0000-0000-000000000002",
                         "currency":"BRL",
                         "amount":30.00}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currency", is("BRL")))
                .andExpect(jsonPath("$.fromFinalBalance", is(70.00)))
                .andExpect(jsonPath("$.toFinalBalance", is(30.00)));
    }

    @Test
    void transfer_nullMetadata_defaultsToEmptyMap() throws Exception {
        ArgumentCaptor<Map<String,Object>> metaCaptor = ArgumentCaptor.forClass(Map.class);

        Mockito.when(transferService.transfer(any(), any(), any(Money.class), anyString(), metaCaptor.capture()))
                .thenReturn(new TransferResult(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                        new BigDecimal("1.00"), new BigDecimal("2.00"), "BRL"));

        // Note: metadata intentionally omitted in payload
        mvc.perform(post("/transfers")
                        .header("Idempotency-Key", "K-NULL")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {"fromWalletId":"00000000-0000-0000-0000-000000000001",
                         "toWalletId":"00000000-0000-0000-0000-000000000002",
                         "currency":"BRL",
                         "amount":10.00}
                        """))
                .andExpect(status().isOk());

        Map<String,Object> captured = metaCaptor.getValue();
        assertThat(captured).isNotNull().isEmpty();
    }

    @Test
    void transfer_withMetadata_passedThroughToService() throws Exception {
        Mockito.when(transferService.transfer(any(), any(), any(Money.class), anyString(), anyMap()))
                .thenReturn(new TransferResult(
                        UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                        new BigDecimal("40.00"), new BigDecimal("60.00"), "BRL"));

        ArgumentCaptor<Map<String,Object>> metaCaptor = ArgumentCaptor.forClass(Map.class);
        Mockito.when(transferService.transfer(any(), any(), any(Money.class), anyString(), metaCaptor.capture()))
                .thenReturn(new TransferResult(
                        UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                        new BigDecimal("40.00"), new BigDecimal("60.00"), "BRL"));

        mvc.perform(post("/transfers")
                        .header("Idempotency-Key", "K-META")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {"fromWalletId":"00000000-0000-0000-0000-000000000001",
                         "toWalletId":"00000000-0000-0000-0000-000000000002",
                         "currency":"BRL",
                         "amount":15.00,
                         "metadata":{"channel":"web","traceId":"abc-123"}}
                        """))
                .andExpect(status().isOk());

        var meta = metaCaptor.getValue();
        assertThat(meta).containsEntry("channel", "web").containsEntry("traceId", "abc-123");
    }

    @Test
    void transfer_withMetadata_passedToService() throws Exception {
        var result = new com.douglas.wallet.core.dto.TransferResult(
                java.util.UUID.randomUUID(), java.util.UUID.randomUUID(), java.util.UUID.randomUUID(),
                new java.math.BigDecimal("70.00"), new java.math.BigDecimal("30.00"), "BRL");

        // Capture strongly typed Map<String, Object>
        org.mockito.ArgumentCaptor<java.util.Map<String, Object>> metaCaptor =
                org.mockito.ArgumentCaptor.forClass((Class) java.util.Map.class);

        org.mockito.Mockito.when(transferService.transfer(
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any(com.douglas.wallet.core.model.Money.class),
                        org.mockito.ArgumentMatchers.anyString(),
                        metaCaptor.capture()))
                .thenReturn(result);

        mvc.perform(post("/transfers")
                        .header("Idempotency-Key", "K-META")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("""
                    {"fromWalletId":"00000000-0000-0000-0000-000000000001",
                     "toWalletId":"00000000-0000-0000-0000-000000000002",
                     "currency":"BRL",
                     "amount":15.00,
                     "metadata":{"channel":"web","traceId":"abc-123"}}
                    """))
                .andExpect(status().isOk());

        // Now the assertion is type-safe
        java.util.Map<String, Object> meta = metaCaptor.getValue();
        org.assertj.core.api.Assertions.assertThat(meta)
                .containsEntry("channel", "web")
                .containsEntry("traceId", "abc-123");
    }

    @Test
    void missingIdempotencyKey_returns400() throws Exception {
        mvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {"fromWalletId":"00000000-0000-0000-0000-000000000001",
                         "toWalletId":"00000000-0000-0000-0000-000000000002",
                         "currency":"BRL",
                         "amount":10.00}
                        """))
                .andExpect(status().isBadRequest());
    }
}
