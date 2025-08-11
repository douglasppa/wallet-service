package com.douglas.wallet.application.service;

import com.douglas.wallet.application.tx.IdempotencyLookupService;
import com.douglas.wallet.core.dto.BalanceSnapshot;
import com.douglas.wallet.core.exception.DomainException;
import com.douglas.wallet.core.exception.InsufficientFundsException;
import com.douglas.wallet.core.exception.WalletNotFoundException;
import com.douglas.wallet.core.model.LedgerEntry;
import com.douglas.wallet.core.model.LedgerEntryType;
import com.douglas.wallet.core.model.Money;
import com.douglas.wallet.core.model.Wallet;
import com.douglas.wallet.core.port.WalletService;
import com.douglas.wallet.persistence.entity.LedgerEntryEntity;
import com.douglas.wallet.persistence.entity.WalletEntity;
import com.douglas.wallet.persistence.mapper.LedgerEntryMapper;
import com.douglas.wallet.persistence.mapper.WalletMapper;
import com.douglas.wallet.persistence.repo.LedgerEntryRepository;
import com.douglas.wallet.persistence.repo.WalletRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class WalletServiceImpl implements WalletService {

    private final WalletRepository walletRepository;
    private final LedgerEntryRepository ledgerRepository;
    private final IdempotencyLookupService lookupService;

    public WalletServiceImpl(WalletRepository walletRepository,
                             LedgerEntryRepository ledgerRepository,
                             IdempotencyLookupService lookupService) {
        this.walletRepository = walletRepository;
        this.ledgerRepository = ledgerRepository;
        this.lookupService = lookupService;
    }

    @Override
    @Transactional
    public Wallet createWallet(UUID ownerId, String currency) {
        Objects.requireNonNull(ownerId, "ownerId");
        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("currency is required");
        }
        if (walletRepository.existsByOwnerId(ownerId)) {
            throw new DomainException("Wallet already exists for owner: " + ownerId);
        }
        WalletEntity e = new WalletEntity();
        e.setOwnerId(ownerId);
        e.setCurrency(currency.toUpperCase());
        e.setBalance(new BigDecimal("0.00"));
        WalletEntity saved = walletRepository.save(e);
        return WalletMapper.toDomain(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public BalanceSnapshot getCurrentBalance(UUID walletId) {
        WalletEntity e = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));
        return new BalanceSnapshot(
                e.getId(),
                e.getBalance(),
                e.getCurrency(),
                Instant.now()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public BalanceSnapshot getBalanceAt(UUID walletId, Instant at) {
        Objects.requireNonNull(at, "at is required");
        WalletEntity e = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));

        BigDecimal net = ledgerRepository.sumNetAmountUpTo(walletId, at);
        return new BalanceSnapshot(
                e.getId(),
                net,
                e.getCurrency(),
                at
        );
    }

    @Override
    @Transactional
    public LedgerEntry deposit(UUID walletId, Money amount, String idempotencyKey, Map<String, Object> metadata) {
        validateMoney(amount);
        final String key = requireIdempotencyKey(idempotencyKey);

        Optional<LedgerEntryEntity> existing = ledgerRepository.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            return LedgerEntryMapper.toDomain(existing.get());
        }

        try {
            WalletEntity w = walletRepository.findByIdForUpdate(walletId)
                    .orElseThrow(() -> new WalletNotFoundException(walletId));

            ensureSameCurrency(w.getCurrency(), amount.currency());

            // Update balance
            w.setBalance(w.getBalance().add(amount.amount()));

            // Append ledger entry (positive amount; direction = DEPOSIT)
            LedgerEntryEntity le = new LedgerEntryEntity();
            le.setWallet(w);
            le.setType(LedgerEntryType.DEPOSIT);
            le.setAmount(amount.amount());
            le.setIdempotencyKey(key);
            le.setMetadata(safeMeta(metadata));
            LedgerEntryEntity saved = ledgerRepository.save(le);

            return LedgerEntryMapper.toDomain(saved);

        } catch (DataIntegrityViolationException ex) {
            // Conflict on UNIQUE(idempotency_key).
            // 1) Mark current TX as rollback-only to avoid partial commit.
            TransactionStatus tx = TransactionAspectSupport.currentTransactionStatus();
            tx.setRollbackOnly();
            // 2) Read existing ledger in a NEW transaction and return it.
            return lookupService.findLedgerByKeyInNewTx(key)
                    .map(LedgerEntryMapper::toDomain)
                    .orElseThrow(() -> ex);
        }
    }

    @Override
    @Transactional
    public LedgerEntry withdraw(UUID walletId, Money amount, String idempotencyKey, Map<String, Object> metadata) {
        validateMoney(amount);
        final String key = requireIdempotencyKey(idempotencyKey);

        Optional<LedgerEntryEntity> existing = ledgerRepository.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            return LedgerEntryMapper.toDomain(existing.get());
        }

        try {
            WalletEntity w = walletRepository.findByIdForUpdate(walletId)
                    .orElseThrow(() -> new WalletNotFoundException(walletId));

            ensureSameCurrency(w.getCurrency(), amount.currency());

            if (w.getBalance().compareTo(amount.amount()) < 0) {
                throw new InsufficientFundsException(w.getId(), amount.amount(), w.getBalance());
            }

            w.setBalance(w.getBalance().subtract(amount.amount()));

            LedgerEntryEntity le = new LedgerEntryEntity();
            le.setWallet(w);
            le.setType(LedgerEntryType.WITHDRAWAL);
            le.setAmount(amount.amount());
            le.setIdempotencyKey(key);
            le.setMetadata(safeMeta(metadata));
            LedgerEntryEntity saved = ledgerRepository.save(le);

            return LedgerEntryMapper.toDomain(saved);

        } catch (DataIntegrityViolationException ex) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            return lookupService.findLedgerByKeyInNewTx(key)
                    .map(LedgerEntryMapper::toDomain)
                    .orElseThrow(() -> ex);
        }
    }

    private static void validateMoney(Money amount) {
        Objects.requireNonNull(amount, "amount");
        if (amount.isZeroOrNegative()) throw new IllegalArgumentException("amount must be > 0");
    }

    private static String requireIdempotencyKey(String key) {
        if (key == null || key.isBlank()) throw new IllegalArgumentException("Idempotency-Key is required");
        return key;
    }

    private static void ensureSameCurrency(String walletCurrency, String moneyCurrency) {
        if (!walletCurrency.equalsIgnoreCase(moneyCurrency)) {
            throw new DomainException("Currency mismatch: wallet=" + walletCurrency + ", amount=" + moneyCurrency);
        }
    }

    private static Map<String, Object> safeMeta(Map<String, Object> metadata) {
        return (metadata == null || metadata.isEmpty()) ? Map.of() : Map.copyOf(metadata);
    }
}
