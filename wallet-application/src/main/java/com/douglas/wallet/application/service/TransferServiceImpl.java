package com.douglas.wallet.application.service;

import com.douglas.wallet.application.tx.IdempotencyLookupService;
import com.douglas.wallet.core.dto.TransferResult;
import com.douglas.wallet.core.exception.DomainException;
import com.douglas.wallet.core.exception.InsufficientFundsException;
import com.douglas.wallet.core.exception.WalletNotFoundException;
import com.douglas.wallet.core.model.LedgerEntryType;
import com.douglas.wallet.core.model.Money;
import com.douglas.wallet.core.port.TransferService;
import com.douglas.wallet.persistence.entity.LedgerEntryEntity;
import com.douglas.wallet.persistence.entity.WalletEntity;
import com.douglas.wallet.persistence.repo.LedgerEntryRepository;
import com.douglas.wallet.persistence.repo.WalletRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class TransferServiceImpl implements TransferService {

    private final WalletRepository walletRepository;
    private final LedgerEntryRepository ledgerRepository;
    private final IdempotencyLookupService lookupService;

    public TransferServiceImpl(WalletRepository walletRepository,
                               LedgerEntryRepository ledgerRepository,
                               IdempotencyLookupService lookupService) {
        this.walletRepository = walletRepository;
        this.ledgerRepository = ledgerRepository;
        this.lookupService = lookupService;
    }

    @Override
    @Transactional
    public TransferResult transfer(UUID fromWalletId, UUID toWalletId, Money amount, String idempotencyKey, Map<String, Object> metadata) {
        validateMoney(amount);
        if (fromWalletId.equals(toWalletId)) {
            throw new DomainException("Cannot transfer to the same wallet");
        }
        final String baseKey = requireIdempotencyKey(idempotencyKey);
        final String outKey = baseKey + ":OUT";
        final String inKey  = baseKey + ":IN";

        // Idempotency fast-path
        Optional<LedgerEntryEntity> outExisting = ledgerRepository.findByIdempotencyKey(outKey);
        if (outExisting.isPresent()) {
            Optional<LedgerEntryEntity> inExisting = ledgerRepository.findByIdempotencyKey(inKey);
            var out = outExisting.get();
            var in  = inExisting.orElseThrow(() -> new IllegalStateException("Transfer OUT exists but IN not found for key " + baseKey));
            BigDecimal fromFinal = out.getWallet().getBalance();
            BigDecimal toFinal   = in.getWallet().getBalance();
            UUID corr = out.getCorrelationId() != null ? out.getCorrelationId() : in.getCorrelationId();
            return new TransferResult(
                    corr,
                    out.getId(),
                    in.getId(),
                    fromFinal,
                    toFinal,
                    out.getWallet().getCurrency()
            );
        }

        try {
            // Deterministic lock order by UUID to avoid deadlocks.
            UUID firstId  = (fromWalletId.compareTo(toWalletId) < 0) ? fromWalletId : toWalletId;
            UUID secondId = firstId.equals(fromWalletId) ? toWalletId : fromWalletId;

            WalletEntity first  = walletRepository.findByIdForUpdate(firstId)
                    .orElseThrow(() -> new WalletNotFoundException(firstId));
            WalletEntity second = walletRepository.findByIdForUpdate(secondId)
                    .orElseThrow(() -> new WalletNotFoundException(secondId));

            // Map references back to from/to semantic
            WalletEntity from = fromWalletId.equals(first.getId()) ? first : second;
            WalletEntity to   = toWalletId.equals(second.getId()) ? second : first;

            ensureSameCurrency(from.getCurrency(), to.getCurrency());
            ensureSameCurrency(from.getCurrency(), amount.currency());

            if (from.getBalance().compareTo(amount.amount()) < 0) {
                throw new InsufficientFundsException(from.getId(), amount.amount(), from.getBalance());
            }

            // Update balances
            from.setBalance(from.getBalance().subtract(amount.amount()));
            to.setBalance(to.getBalance().add(amount.amount()));

            // Correlate both entries
            UUID correlation = UUID.randomUUID();

            LedgerEntryEntity out = new LedgerEntryEntity();
            out.setWallet(from);
            out.setType(LedgerEntryType.TRANSFER_OUT);
            out.setAmount(amount.amount());
            out.setCorrelationId(correlation);
            out.setIdempotencyKey(outKey);
            out.setMetadata(safeMeta(metadata));
            ledgerRepository.save(out);

            LedgerEntryEntity in = new LedgerEntryEntity();
            in.setWallet(to);
            in.setType(LedgerEntryType.TRANSFER_IN);
            in.setAmount(amount.amount());
            in.setCorrelationId(correlation);
            in.setIdempotencyKey(inKey);
            in.setMetadata(safeMeta(metadata));
            ledgerRepository.save(in);

            return new TransferResult(
                    correlation,
                    out.getId(),
                    in.getId(),
                    from.getBalance(),
                    to.getBalance(),
                    from.getCurrency()
            );

        } catch (DataIntegrityViolationException ex) {
            // Mark current TX as rollback-only, then read OUT/IN idempotent records in a NEW TX
            TransactionStatus tx = TransactionAspectSupport.currentTransactionStatus();
            tx.setRollbackOnly();

            LedgerEntryEntity out = lookupService.findLedgerByKeyInNewTx(outKey)
                    .orElseThrow(() -> ex);
            LedgerEntryEntity in  = lookupService.findLedgerByKeyInNewTx(inKey)
                    .orElseThrow(() -> ex);

            return new TransferResult(
                    out.getCorrelationId(),
                    out.getId(),
                    in.getId(),
                    out.getWallet().getBalance(),
                    in.getWallet().getBalance(),
                    out.getWallet().getCurrency()
            );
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

    private static void ensureSameCurrency(String c1, String c2) {
        if (!c1.equalsIgnoreCase(c2)) {
            throw new DomainException("Currency mismatch: " + c1 + " vs " + c2);
        }
    }

    private static Map<String, Object> safeMeta(Map<String, Object> metadata) {
        return (metadata == null || metadata.isEmpty()) ? Map.of() : Map.copyOf(metadata);
    }
}
