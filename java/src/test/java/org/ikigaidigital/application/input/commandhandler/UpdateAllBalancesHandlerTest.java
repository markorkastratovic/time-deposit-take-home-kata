package org.ikigaidigital.application.input.commandhandler;

import org.ikigaidigital.application.input.command.UpdateAllBalances;
import org.ikigaidigital.application.output.repository.TimeDepositRepository;
import org.ikigaidigital.application.output.transaction.TransactionRunner;
import org.ikigaidigital.domain.model.TimeDeposit;
import org.ikigaidigital.domain.service.TimeDepositCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class UpdateAllBalancesHandlerTest {

    private TimeDepositRepository repository;
    private CountingTransactionRunner transactionRunner;
    private UpdateAllBalancesHandler handler;

    @BeforeEach
    void setUp() {
        repository = mock(TimeDepositRepository.class);
        transactionRunner = new CountingTransactionRunner();
        // Real calculator: the handler must apply exactly the existing calculation.
        handler = new UpdateAllBalancesHandler(repository, new TimeDepositCalculator(), transactionRunner);
        when(repository.saveAll(anyList())).thenReturn(Mono.empty());
    }

    @Test
    void appliesInterestAndSavesAllDeposits() {
        when(repository.findAllForUpdate()).thenReturn(Flux.just(
                new TimeDeposit(1, "basic", 1234567.00, 45),
                new TimeDeposit(2, "student", 1000.00, 366),
                new TimeDeposit(3, "premium", 1000.00, 46)
        ));

        StepVerifier.create(handler.handle(new UpdateAllBalances())).verifyComplete();

        List<TimeDeposit> saved = captureSaved();
        assertThat(saved).extracting(TimeDeposit::getId).containsExactly(1, 2, 3);
        assertThat(saved).extracting(TimeDeposit::getBalance)
                .containsExactly(1235595.81, 1000.00, 1004.17);
    }

    @Test
    void doesNotChangeDays() {
        when(repository.findAllForUpdate()).thenReturn(Flux.just(new TimeDeposit(1, "basic", 1000.00, 45)));

        StepVerifier.create(handler.handle(new UpdateAllBalances())).verifyComplete();

        assertThat(captureSaved()).extracting(TimeDeposit::getDays).containsExactly(45);
    }

    @Test
    void runsReadAndSaveInsideOneTransaction() {
        when(repository.findAllForUpdate()).thenReturn(Flux.just(new TimeDeposit(1, "basic", 1000.00, 45)));

        StepVerifier.create(handler.handle(new UpdateAllBalances())).verifyComplete();

        assertThat(transactionRunner.invocations).isEqualTo(1);
    }

    @Test
    void touchesNoRepositoryUntilTheTransactionSubscribes() {
        // A runner that never subscribes to the work: nothing may be read or saved outside the transaction.
        TransactionRunner nonSubscribingRunner = new TransactionRunner() {
            @Override
            public <T> Mono<T> inTransaction(Mono<T> work) {
                return Mono.empty();
            }
        };
        handler = new UpdateAllBalancesHandler(repository, new TimeDepositCalculator(), nonSubscribingRunner);

        StepVerifier.create(handler.handle(new UpdateAllBalances())).verifyComplete();

        verifyNoInteractions(repository);
    }

    @Test
    void doesNotSaveWhenLoadingFails() {
        when(repository.findAllForUpdate()).thenReturn(Flux.error(new IllegalStateException("db down")));

        StepVerifier.create(handler.handle(new UpdateAllBalances()))
                .expectError(IllegalStateException.class)
                .verify();

        verify(repository, never()).saveAll(any());
    }

    @Test
    void savesEmptyListWhenThereAreNoDeposits() {
        when(repository.findAllForUpdate()).thenReturn(Flux.empty());

        StepVerifier.create(handler.handle(new UpdateAllBalances())).verifyComplete();

        assertThat(captureSaved()).isEmpty();
    }

    @SuppressWarnings("unchecked")
    private List<TimeDeposit> captureSaved() {
        ArgumentCaptor<List<TimeDeposit>> captor = ArgumentCaptor.forClass(List.class);
        verify(repository).saveAll(captor.capture());
        return captor.getValue();
    }

    /** Pass-through transaction runner that counts how often a transaction was started. */
    private static class CountingTransactionRunner implements TransactionRunner {
        int invocations;

        @Override
        public <T> Mono<T> inTransaction(Mono<T> work) {
            invocations++;
            return work;
        }
    }
}
