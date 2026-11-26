package org.ikigaidigital.infrastructure.output.persistence.mapper;

import org.ikigaidigital.application.input.query.TimeDepositWithWithdrawals;
import org.ikigaidigital.domain.model.Withdrawal;
import org.ikigaidigital.infrastructure.output.persistence.row.TimeDepositWithdrawalRow;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TimeDepositRowAggregatorTest {

    private final TimeDepositRowAggregator aggregator = new TimeDepositRowAggregator();

    @Test
    void collectsAllRowsOfADepositIntoOneModelKeepingWithdrawalOrder() {
        List<TimeDepositWithdrawalRow> rows = List.of(
                row(6, 1, "500.00", LocalDate.of(2026, 9, 20)),
                row(6, 2, "250.00", LocalDate.of(2026, 10, 20)));

        TimeDepositWithWithdrawals result = aggregator.aggregate(rows);

        assertThat(result).isEqualTo(new TimeDepositWithWithdrawals(6, "premium", new BigDecimal("20000.00"), 46,
                List.of(new Withdrawal(1, 6, new BigDecimal("500.00"), LocalDate.of(2026, 9, 20)),
                        new Withdrawal(2, 6, new BigDecimal("250.00"), LocalDate.of(2026, 10, 20)))));
    }

    @Test
    void depositWithoutWithdrawalsGetsAnEmptyList() {
        // LEFT JOIN without a match: one row with null withdrawal columns.
        TimeDepositWithdrawalRow onlyDeposit = new TimeDepositWithdrawalRow(
                1, "basic", 30, new BigDecimal("10000.00"), null, null, null);

        TimeDepositWithWithdrawals result = aggregator.aggregate(List.of(onlyDeposit));

        assertThat(result.withdrawals()).isNotNull().isEmpty();
        assertThat(result.id()).isEqualTo(1);
        assertThat(result.balance()).isEqualByComparingTo("10000.00");
    }

    private static TimeDepositWithdrawalRow row(int depositId, int withdrawalId, String amount, LocalDate date) {
        return new TimeDepositWithdrawalRow(depositId, "premium", 46, new BigDecimal("20000.00"),
                withdrawalId, new BigDecimal(amount), date);
    }
}
