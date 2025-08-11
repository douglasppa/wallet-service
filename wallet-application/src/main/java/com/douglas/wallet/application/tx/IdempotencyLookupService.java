package com.douglas.wallet.application.tx;

import com.douglas.wallet.persistence.entity.LedgerEntryEntity;
import com.douglas.wallet.persistence.repo.LedgerEntryRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
public class IdempotencyLookupService {

    private final LedgerEntryRepository ledgerRepository;

    public IdempotencyLookupService(LedgerEntryRepository ledgerRepository) {
        this.ledgerRepository = ledgerRepository;
    }

    /**
     * Fetches a ledger entry using a NEW transaction (independent of the caller's TX).
     * Useful after marking the caller TX for rollback to avoid partial commits.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public Optional<LedgerEntryEntity> findLedgerByKeyInNewTx(String idempotencyKey) {
        return ledgerRepository.findByIdempotencyKey(idempotencyKey);
    }
}
