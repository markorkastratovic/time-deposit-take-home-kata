package org.ikigaidigital.infrastructure.output.persistence.row;

import org.springframework.data.relational.core.mapping.Column;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * One flat row (tuple) of the time_deposits LEFT JOIN withdrawals query: one row per deposit-withdrawal pair.
 * The withdrawal columns are all null for a deposit without withdrawals.
 * Not an entity: relationships are never mapped in persistence; rows are grouped by
 * {@link org.ikigaidigital.infrastructure.output.persistence.mapper.TimeDepositRowAggregator}.
 */
public record TimeDepositWithdrawalRow(
        @Column("time_deposit_id") Integer timeDepositId,
        @Column("plan_type") String planType,
        @Column("days") Integer days,
        @Column("balance") BigDecimal balance,
        @Column("withdrawal_id") Integer withdrawalId,
        @Column("withdrawal_amount") BigDecimal withdrawalAmount,
        @Column("withdrawal_date") LocalDate withdrawalDate
) {
}
