package com.douglas.wallet.persistence.repo;

import com.douglas.wallet.core.model.LedgerEntryType;
import com.douglas.wallet.persistence.TestApplication;
import com.douglas.wallet.persistence.entity.LedgerEntryEntity;
import com.douglas.wallet.persistence.entity.WalletEntity;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

import jakarta.annotation.Resource;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ContextConfiguration(classes = TestApplication.class)
@ImportAutoConfiguration(FlywayAutoConfiguration.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LedgerEntryRepositoryTest {

    // Start the container explicitly in a static block to guarantee it's ready
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("wallet")
                    .withUsername("wallet")
                    .withPassword("wallet");

    static {
        postgres.start();
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", postgres::getJdbcUrl);
        r.add("spring.datasource.username", postgres::getUsername);
        r.add("spring.datasource.password", postgres::getPassword);
        r.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        r.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        r.add("spring.flyway.enabled", () -> "true");
        r.add("spring.jpa.show-sql", () -> "false");
    }

    @Resource WalletRepository walletRepository;
    @Resource LedgerEntryRepository ledgerRepository;

    WalletEntity wallet;

    @BeforeAll
    void setup() {
        wallet = new WalletEntity();
        wallet.setOwnerId(java.util.UUID.randomUUID());
        wallet.setCurrency("BRL");
        wallet.setBalance(new BigDecimal("0.00"));
        wallet = walletRepository.save(wallet);

        var t1 = Instant.parse("2025-01-01T00:00:00Z");
        createEntry(wallet, LedgerEntryType.DEPOSIT, "100.00", "K1", Map.of("note","seed"), t1);

        var t2 = Instant.parse("2025-01-02T00:00:00Z");
        createEntry(wallet, LedgerEntryType.WITHDRAWAL, "30.00", "K2", Map.of(), t2);

        var t3 = Instant.parse("2025-01-03T00:00:00Z");
        createEntry(wallet, LedgerEntryType.TRANSFER_IN, "50.00", "K3", Map.of("corr","abc"), t3);
    }

    @AfterAll
    void stop() { postgres.stop(); }

    @Test
    void sumNetAmountUpTo_respectsTypeDirection() {
        var atT2 = Instant.parse("2025-01-02T12:00:00Z");
        var sumAtT2 = ledgerRepository.sumNetAmountUpTo(wallet.getId(), atT2);
        assertThat(sumAtT2).isEqualByComparingTo("70.00");

        var atT4 = Instant.parse("2025-01-04T00:00:00Z");
        var sumAtT4 = ledgerRepository.sumNetAmountUpTo(wallet.getId(), atT4);
        assertThat(sumAtT4).isEqualByComparingTo("120.00");
    }

    @Test
    void metadata_jsonb_roundTrip_ok() {
        var any = ledgerRepository.findByIdempotencyKey("K1").orElseThrow();
        assertThat(any.getMetadata()).containsEntry("note", "seed");
    }

    private void createEntry(
            WalletEntity w, LedgerEntryType type, String amount, String key, Map<String,Object> meta, Instant createdAt) {

        var e = new LedgerEntryEntity();
        e.setWallet(w);
        e.setType(type);
        e.setAmount(new BigDecimal(amount));
        e.setIdempotencyKey(key);
        e.setMetadata(meta);
        e.setCreatedAt(createdAt);
        ledgerRepository.save(e);
    }
}
