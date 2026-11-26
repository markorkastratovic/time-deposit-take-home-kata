package org.ikigaidigital.infrastructure.output.persistence.transaction;

import lombok.RequiredArgsConstructor;
import org.ikigaidigital.application.output.transaction.TransactionRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;

/**
 * Implements the TransactionRunner port with Spring's reactive TransactionalOperator (backed by the R2DBC
 * transaction manager), so every R2DBC repository call inside {@code work} uses the same connection and transaction.
 */
@Component
@RequiredArgsConstructor
public class SpringTransactionRunner implements TransactionRunner {

    private final TransactionalOperator transactionalOperator;

    @Override
    public <T> Mono<T> inTransaction(Mono<T> work) {
        return transactionalOperator.transactional(work);
    }
}
