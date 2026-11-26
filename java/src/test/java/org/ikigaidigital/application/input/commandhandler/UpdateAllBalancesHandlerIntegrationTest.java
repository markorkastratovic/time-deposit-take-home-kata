package org.ikigaidigital.application.input.commandhandler;

import org.ikigaidigital.TestcontainersConfiguration;
import org.ikigaidigital.application.input.command.UpdateAllBalances;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import reactor.test.StepVerifier;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.ikigaidigital.DatabaseTestSupport.balances;
import static org.ikigaidigital.DatabaseTestSupport.clean;
import static org.ikigaidigital.DatabaseTestSupport.insertTimeDeposit;

/**
 * Runs the update use case against a real Postgres, as several replicas would.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Import(TestcontainersConfiguration.class)
class UpdateAllBalancesHandlerIntegrationTest {

    @Autowired
    private UpdateAllBalancesHandler handler;

    @Autowired
    private DatabaseClient db;

    @BeforeEach
    void setUp() {
        clean(db);
    }

    @Test
    void updatesBalancesInTheDatabase() {
        insertTimeDeposit(db, 1, "basic", "1234567.00", 45);

        StepVerifier.create(handler.handle(new UpdateAllBalances())).verifyComplete();

        assertThat(balances(db)).containsExactly(new BigDecimal("1235595.81"));
    }

    @Test
    void concurrentUpdatesAreSerializedAndNoUpdateIsLost() {
        insertTimeDeposit(db, 1, "basic", "1000.00", 45);

        // Two concurrent calls, e.g. from two replicas. Each must apply one month of interest:
        // 1000.00 -> 1000.83 -> 1001.66. Without the row lock both would read 1000.00 and end at 1000.83.
        Mono<Void> first = handler.handle(new UpdateAllBalances()).subscribeOn(Schedulers.parallel());
        Mono<Void> second = handler.handle(new UpdateAllBalances()).subscribeOn(Schedulers.parallel());
        StepVerifier.create(Mono.when(first, second)).verifyComplete();

        assertThat(balances(db)).containsExactly(new BigDecimal("1001.66"));
    }
}
