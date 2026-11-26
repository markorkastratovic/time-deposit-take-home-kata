package org.ikigaidigital.application.input.commandhandler;

import lombok.RequiredArgsConstructor;
import org.ikigaidigital.application.input.command.UpdateAllBalances;
import org.ikigaidigital.application.output.repository.TimeDepositRepository;
import org.ikigaidigital.application.output.transaction.TransactionRunner;
import org.ikigaidigital.domain.service.TimeDepositCalculator;
import reactor.core.publisher.Mono;

/**
 * Use case: apply one month of interest to all time deposits.
 * Plain class with no Spring annotations; it is registered as a bean in infrastructure/config.
 */
@RequiredArgsConstructor
public class UpdateAllBalancesHandler {

    private final TimeDepositRepository timeDepositRepository;
    private final TimeDepositCalculator timeDepositCalculator;
    private final TransactionRunner transactionRunner;

    /**
     * Read, calculate and save run in one transaction, with the rows locked while it runs (see
     * {@link TimeDepositRepository#findAllForUpdate()}), so concurrent calls from other replicas are serialized.
     * Assumption: only the balance changes; {@code days} is left as is, because the calculator does not change it.
     */
    public Mono<Void> handle(UpdateAllBalances command) {
        // Mono.defer: no repository call happens until the transaction subscribes to the work.
        Mono<Void> work = Mono.defer(() -> timeDepositRepository.findAllForUpdate()
                // Collected into one list because the existing calculator works on a List.
                // Fine for the current data size; switch to buffer(n) if it grows.
                .collectList()
                .flatMap(timeDeposits -> {
                    timeDepositCalculator.updateBalance(timeDeposits);
                    return timeDepositRepository.saveAll(timeDeposits);
                }));

        return transactionRunner.inTransaction(work);
    }
}
