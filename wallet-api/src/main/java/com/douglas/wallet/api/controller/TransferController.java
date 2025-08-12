package com.douglas.wallet.api.controller;

import com.douglas.wallet.api.dto.ErrorResponse;
import com.douglas.wallet.api.dto.TransferRequest;
import com.douglas.wallet.api.dto.TransferResponse;
import com.douglas.wallet.api.mapper.ApiMappers;
import com.douglas.wallet.core.port.TransferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "Transfers", description = "Transfer funds between wallets")
@RestController
@RequestMapping("/transfers")
public class TransferController {

    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @Operation(
            summary = "Transfer funds",
            description = "Transfers money from one wallet to another atomically. This operation is idempotent by Idempotency-Key."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Transfer recorded",
                    content = @Content(schema = @Schema(implementation = TransferResponse.class))),
            @ApiResponse(responseCode = "400", description = "Missing/invalid Idempotency-Key or request body",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Wallet not found",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflict (idempotency/constraint)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Business rule violation (e.g., currency mismatch, same wallet, insufficient funds)",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected error",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping
    public ResponseEntity<TransferResponse> transfer(
            @Parameter(
                    name = "Idempotency-Key",
                    in = ParameterIn.HEADER,
                    required = true,
                    description = "A unique key for this operation to guarantee idempotency",
                    example = "550e8400-e29b-41d4-a716-446655440000"
            )
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody TransferRequest request
    ) {
        var money = ApiMappers.toMoney(request.currency(), request.amount());
        Map<String, Object> meta = request.metadata() == null ? Map.of() : request.metadata();

        var result = transferService.transfer(
                request.fromWalletId(),
                request.toWalletId(),
                money,
                idempotencyKey,
                meta
        );

        var response = new TransferResponse(
                result.correlationId(),
                result.fromLedgerEntryId(),
                result.toLedgerEntryId(),
                result.fromFinalBalance(),
                result.toFinalBalance(),
                result.currency()
        );
        return ResponseEntity.ok(response);
    }
}
