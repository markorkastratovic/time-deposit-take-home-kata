package org.ikigaidigital.infrastructure.output.persistence.mapper;

import org.ikigaidigital.application.input.query.TimeDepositWithWithdrawals;
import org.ikigaidigital.domain.model.Withdrawal;
import org.ikigaidigital.infrastructure.output.persistence.row.TimeDepositWithdrawalRow;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Collects the joined rows of one time deposit into one read model.
 */
@Component
public class TimeDepositRowAggregator {

    /**
     * @param rows all rows of the same time deposit, in withdrawal order; never empty (LEFT JOIN returns
     *             at least one row per deposit)
     */
    public TimeDepositWithWithdrawals aggregate(List<TimeDepositWithdrawalRow> rows) {
        TimeDepositWithdrawalRow deposit = rows.get(0);
        List<Withdrawal> withdrawals = rows.stream()
                // LEFT JOIN: a deposit without withdrawals comes back as one row with null withdrawal columns.
                .filter(row -> row.withdrawalId() != null)
                .map(row -> new Withdrawal(row.withdrawalId(), row.timeDepositId(),
                        row.withdrawalAmount(), row.withdrawalDate()))
                .toList();

        return new TimeDepositWithWithdrawals(
                deposit.timeDepositId(), deposit.planType(), deposit.balance(), deposit.days(), withdrawals);
    }
}
