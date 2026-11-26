package org.ikigaidigital.application.output.repository;

import org.ikigaidigital.domain.model.TimeDeposit;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Write-side output port. Reads for the API go through {@link TimeDepositQueryRepository}.
 */
public interface TimeDepositRepository {

    /**
     * Loads all time deposits and locks their rows (SELECT ... FOR UPDATE) until the surrounding transaction ends.
     * The service runs in multiple replicas: the lock makes a concurrent balance update wait for this one to commit,
     * instead of reading stale balances and overwriting the result.
     * Must be called inside {@link org.ikigaidigital.application.output.transaction.TransactionRunner#inTransaction}.
     */
    Flux<TimeDeposit> findAllForUpdate();

    Mono<Void> saveAll(List<TimeDeposit> timeDeposits);
}
