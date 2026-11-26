package org.ikigaidigital.application.output.transaction;

import reactor.core.publisher.Mono;

/**
 * Output port for transaction boundaries, so the application layer does not depend on Spring transactions.
 * Implemented in infrastructure (e.g. with Spring's TransactionalOperator).
 */
public interface TransactionRunner {

    /**
     * Runs {@code work} in a single transaction: commits when it completes, rolls back when it errors.
     */
    <T> Mono<T> inTransaction(Mono<T> work);
}
