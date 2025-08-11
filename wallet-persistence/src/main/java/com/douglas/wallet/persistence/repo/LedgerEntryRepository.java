package com.douglas.wallet.persistence.repo;

import com.douglas.wallet.persistence.entity.LedgerEntryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntryEntity, UUID> {

    Optional<LedgerEntryEntity> findByIdempotencyKey(String idempotencyKey);

    /**
     * Net balance up to 'at', interpreting 'amount' as positive and applying direction by type.
     * DEPOSIT/TRANSFER_IN = +amount, WITHDRAWAL/TRANSFER_OUT = -amount
     */
    @Query(value = """
            select coalesce(sum(
                case
                  when type in ('DEPOSIT','TRANSFER_IN') then amount
                  else -amount
                end
            ), 0)
            from ledger_entry
            where wallet_id = :walletId
              and created_at <= :at
            """,
            nativeQuery = true)
    BigDecimal sumNetAmountUpTo(@Param("walletId") UUID walletId, @Param("at") Instant at);
}
