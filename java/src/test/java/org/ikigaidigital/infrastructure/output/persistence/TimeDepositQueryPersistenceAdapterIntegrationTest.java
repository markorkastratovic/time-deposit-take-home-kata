package org.ikigaidigital.infrastructure.output.persistence;

import org.ikigaidigital.TestcontainersConfiguration;
import org.ikigaidigital.application.input.query.TimeDepositWithWithdrawals;
import org.ikigaidigital.domain.model.Withdrawal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.ikigaidigital.DatabaseTestSupport.clean;
import static org.ikigaidigital.DatabaseTestSupport.insertTimeDeposit;
import static org.ikigaidigital.DatabaseTestSupport.insertWithdrawal;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Import(TestcontainersConfiguration.class)
class TimeDepositQueryPersistenceAdapterIntegrationTest {

    @Autowired
    private TimeDepositQueryPersistenceAdapter adapter;

    @Autowired
    private DatabaseClient db;

    @BeforeEach
    void setUp() {
        clean(db);
    }

    @Test
    void returnsEachDepositOnceWithItsWithdrawalsOrderedById() {
        // Inserted out of order on purpose: the query must order deposits and withdrawals by id.
        insertTimeDeposit(db, 3, "premium", "20000.00", 46);
        insertTimeDeposit(db, 1, "basic", "10000.00", 30);
        insertTimeDeposit(db, 2, "student", "5000.00", 365);
        insertWithdrawal(db, 12, 3, "250.00", LocalDate.of(2026, 10, 20));
        insertWithdrawal(db, 11, 3, "500.00", LocalDate.of(2026, 9, 20));
        insertWithdrawal(db, 10, 2, "50.00", LocalDate.of(2026, 9, 15));

        StepVerifier.create(adapter.findAllWithWithdrawals().collectList())
                .assertNext(deposits -> assertThat(deposits).containsExactly(
                        new TimeDepositWithWithdrawals(1, "basic", new BigDecimal("10000.00"), 30, List.of()),
                        new TimeDepositWithWithdrawals(2, "student", new BigDecimal("5000.00"), 365, List.of(
                                new Withdrawal(10, 2, new BigDecimal("50.00"), LocalDate.of(2026, 9, 15)))),
                        new TimeDepositWithWithdrawals(3, "premium", new BigDecimal("20000.00"), 46, List.of(
                                new Withdrawal(11, 3, new BigDecimal("500.00"), LocalDate.of(2026, 9, 20)),
                                new Withdrawal(12, 3, new BigDecimal("250.00"), LocalDate.of(2026, 10, 20))))))
                .verifyComplete();
    }

    @Test
    void returnsEmptyWhenThereAreNoDeposits() {
        StepVerifier.create(adapter.findAllWithWithdrawals()).verifyComplete();
    }
}
