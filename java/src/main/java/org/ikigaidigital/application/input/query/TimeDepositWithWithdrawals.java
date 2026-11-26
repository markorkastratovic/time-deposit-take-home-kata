package org.ikigaidigital.application.input.query;

import org.ikigaidigital.domain.model.Withdrawal;

import java.math.BigDecimal;
import java.util.List;

/**
 * Read model (CQRS read side) for {@link GetAllTimeDeposits}: a time deposit with its withdrawals.
 * Deliberately not built from the domain TimeDeposit: the read side needs no domain behavior, and balance
 * stays BigDecimal straight from the NUMERIC column instead of going through the domain's Double.
 * {@code withdrawals} is never null; a deposit without withdrawals has an empty list.
 */
public record TimeDepositWithWithdrawals(
        Integer id,
        String planType,
        BigDecimal balance,
        Integer days,
        List<Withdrawal> withdrawals
) {
}
