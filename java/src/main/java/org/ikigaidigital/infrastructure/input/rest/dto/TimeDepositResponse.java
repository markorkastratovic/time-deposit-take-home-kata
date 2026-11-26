package org.ikigaidigital.infrastructure.input.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

/**
 * A time deposit as returned by GET /api/time-deposits.
 * Assumption: balance is exposed as BigDecimal (money should not be sent as a floating-point value),
 * even though the domain TimeDeposit holds it as Double.
 */
@Schema(name = "TimeDeposit", description = "A time deposit with its withdrawals")
public record TimeDepositResponse(
        @Schema(description = "Time deposit id", example = "6", requiredMode = Schema.RequiredMode.REQUIRED)
        Integer id,

        @Schema(description = "Plan type: basic, student or premium", example = "premium",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String planType,

        @Schema(description = "Current balance, 2 decimals", example = "20083.33",
                requiredMode = Schema.RequiredMode.REQUIRED)
        BigDecimal balance,

        @Schema(description = "Age of the deposit in days", example = "46", requiredMode = Schema.RequiredMode.REQUIRED)
        Integer days,

        @Schema(description = "Withdrawals ordered by id; empty if there are none",
                requiredMode = Schema.RequiredMode.REQUIRED)
        List<WithdrawalResponse> withdrawals
) {
}
