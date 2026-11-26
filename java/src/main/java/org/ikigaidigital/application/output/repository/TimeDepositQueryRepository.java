package org.ikigaidigital.application.output.repository;

import org.ikigaidigital.application.input.query.TimeDepositWithWithdrawals;
import reactor.core.publisher.Flux;

/**
 * Read-side output port (CQRS). The write side uses {@link TimeDepositRepository}.
 */
public interface TimeDepositQueryRepository {

    /**
     * All time deposits ordered by id, each with its withdrawals ordered by id.
     * Implementations must load everything in a single query (no N+1).
     */
    Flux<TimeDepositWithWithdrawals> findAllWithWithdrawals();
}
