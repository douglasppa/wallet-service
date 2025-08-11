package com.douglas.wallet.core.port;

import com.douglas.wallet.core.dto.TransferResult;
import com.douglas.wallet.core.model.Money;

import java.util.Map;
import java.util.UUID;

public interface TransferService {

    TransferResult transfer(UUID fromWalletId, UUID toWalletId, Money amount, String idempotencyKey, Map<String, Object> metadata);
}
