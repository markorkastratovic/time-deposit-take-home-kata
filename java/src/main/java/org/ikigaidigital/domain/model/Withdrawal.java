package org.ikigaidigital.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A withdrawal from a time deposit.
 * Assumption: amount is BigDecimal (money). TimeDeposit keeps Double only because its API must not change.
 */
public record Withdrawal(
        Integer id,
        Integer timeDepositId,
        BigDecimal amount,
        LocalDate date
) {
}
