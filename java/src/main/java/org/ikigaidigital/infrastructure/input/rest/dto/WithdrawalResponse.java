package org.ikigaidigital.infrastructure.input.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A withdrawal nested inside {@link TimeDepositResponse}, mirroring the withdrawals table.
 */
@Schema(name = "Withdrawal", description = "A withdrawal from the time deposit it is nested in")
public record WithdrawalResponse(
        @Schema(description = "Withdrawal id", example = "3", requiredMode = Schema.RequiredMode.REQUIRED)
        Integer id,

        @Schema(description = "Withdrawn amount, 2 decimals", example = "500.00",
                requiredMode = Schema.RequiredMode.REQUIRED)
        BigDecimal amount,

        @Schema(description = "Withdrawal date", example = "2026-09-20", requiredMode = Schema.RequiredMode.REQUIRED)
        LocalDate date
) {
}
