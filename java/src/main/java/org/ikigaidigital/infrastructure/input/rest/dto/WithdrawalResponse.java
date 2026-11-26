package org.ikigaidigital.infrastructure.input.rest.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A withdrawal nested inside {@link TimeDepositResponse}, mirroring the withdrawals table.
 */
public record WithdrawalResponse(
        Integer id,
        BigDecimal amount,
        LocalDate date
) {
}
