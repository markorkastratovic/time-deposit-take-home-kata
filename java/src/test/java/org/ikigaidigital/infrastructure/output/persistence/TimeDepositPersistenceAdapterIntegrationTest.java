package org.ikigaidigital.infrastructure.output.persistence;

import org.ikigaidigital.TestcontainersConfiguration;
import org.ikigaidigital.application.output.transaction.TransactionRunner;
import org.ikigaidigital.domain.model.TimeDeposit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.ikigaidigital.DatabaseTestSupport.balances;
import static org.ikigaidigital.DatabaseTestSupport.clean;
import static org.ikigaidigital.DatabaseTestSupport.insertTimeDeposit;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Import(TestcontainersConfiguration.class)
class TimeDepositPersistenceAdapterIntegrationTest {

    @Autowired
    private TimeDepositPersistenceAdapter adapter;

    @Autowired
    private TransactionRunner transactionRunner;

    @Autowired
    private DatabaseClient db;

    @BeforeEach
    void setUp() {
        clean(db);
    }

    @Test
    void findAllForUpdateMapsRowsToDomainOrderedById() {
        insertTimeDeposit(db, 2, "premium", "2000.50", 60);
        insertTimeDeposit(db, 1, "basic", "1234567.00", 45);

        StepVerifier.create(transactionRunner.inTransaction(adapter.findAllForUpdate().collectList()))
                .assertNext(deposits -> {
                    assertThat(deposits).extracting(TimeDeposit::getId).containsExactly(1, 2);
                    assertThat(deposits).extracting(TimeDeposit::getPlanType).containsExactly("basic", "premium");
                    assertThat(deposits).extracting(TimeDeposit::getBalance).containsExactly(1234567.00, 2000.50);
                    assertThat(deposits).extracting(TimeDeposit::getDays).containsExactly(45, 60);
                })
                .verifyComplete();
    }

    @Test
    void saveAllUpdatesExistingRows() {
        insertTimeDeposit(db, 1, "basic", "1000.00", 45);
        insertTimeDeposit(db, 2, "student", "500.00", 100);

        Mono<Void> save = adapter.saveAll(List.of(
                new TimeDeposit(1, "basic", 1000.83, 45),
                new TimeDeposit(2, "student", 501.25, 100)));

        StepVerifier.create(save).verifyComplete();

        assertThat(balances(db)).containsExactly(new BigDecimal("1000.83"), new BigDecimal("501.25"));
    }

    @Test
    void findAllForUpdateMakesAConcurrentTransactionWaitUntilCommit() {
        insertTimeDeposit(db, 1, "basic", "1000.00", 45);
        AtomicLong firstAboutToCommit = new AtomicLong();
        AtomicLong secondReadDone = new AtomicLong();

        // First transaction locks the rows and holds the lock for a while before committing.
        Mono<Void> first = transactionRunner.inTransaction(adapter.findAllForUpdate().collectList()
                .delayElement(Duration.ofMillis(700))
                .doOnNext(ignored -> firstAboutToCommit.set(System.nanoTime()))
                .then());
        // Second transaction starts while the first one holds the lock.
        Mono<Void> second = Mono.delay(Duration.ofMillis(200))
                .then(transactionRunner.inTransaction(adapter.findAllForUpdate().collectList()
                        .doOnNext(ignored -> secondReadDone.set(System.nanoTime()))
                        .then()));

        StepVerifier.create(Mono.when(first, second)).verifyComplete();

        assertThat(secondReadDone.get()).isGreaterThan(firstAboutToCommit.get());
    }
}
