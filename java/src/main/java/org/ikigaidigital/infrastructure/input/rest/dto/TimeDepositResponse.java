package org.ikigaidigital.infrastructure.input.rest.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * A time deposit as returned by GET /api/time-deposits.
 * Assumption: balance is exposed as BigDecimal (money should not be sent as a floating-point value),
 * even though the domain TimeDeposit holds it as Double.
 */
public record TimeDepositResponse(
        Integer id,
        String planType,
        BigDecimal balance,
        Integer days,
        List<WithdrawalResponse> withdrawals
) {
}
