package org.ikigaidigital;

import org.springframework.r2dbc.core.DatabaseClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Small helpers to prepare table contents in integration tests with plain SQL, independent of the code under test.
 */
public final class DatabaseTestSupport {

    private DatabaseTestSupport() {
    }

    public static void clean(DatabaseClient db) {
        db.sql("DELETE FROM withdrawals").then().block();
        db.sql("DELETE FROM time_deposits").then().block();
    }

    public static void insertTimeDeposit(DatabaseClient db, int id, String planType, String balance, int days) {
        db.sql("INSERT INTO time_deposits (id, plan_type, days, balance) VALUES (:id, :planType, :days, :balance)")
                .bind("id", id)
                .bind("planType", planType)
                .bind("days", days)
                .bind("balance", new BigDecimal(balance))
                .then()
                .block();
    }

    /** Balances of all time deposits, ordered by id. */
    public static List<BigDecimal> balances(DatabaseClient db) {
        return db.sql("SELECT balance FROM time_deposits ORDER BY id")
                .map(row -> row.get("balance", BigDecimal.class))
                .all()
                .collectList()
                .block();
    }

    public static void insertWithdrawal(DatabaseClient db, int id, int timeDepositId, String amount, LocalDate date) {
        db.sql("INSERT INTO withdrawals (id, time_deposit_id, amount, date) VALUES (:id, :timeDepositId, :amount, :date)")
                .bind("id", id)
                .bind("timeDepositId", timeDepositId)
                .bind("amount", new BigDecimal(amount))
                .bind("date", date)
                .then()
                .block();
    }
}
