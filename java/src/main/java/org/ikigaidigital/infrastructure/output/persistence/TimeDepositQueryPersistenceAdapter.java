package org.ikigaidigital.infrastructure.output.persistence;

import lombok.RequiredArgsConstructor;
import org.ikigaidigital.application.input.query.TimeDepositWithWithdrawals;
import org.ikigaidigital.application.output.repository.TimeDepositQueryRepository;
import org.ikigaidigital.infrastructure.output.persistence.mapper.TimeDepositRowAggregator;
import org.ikigaidigital.infrastructure.output.persistence.r2dbc.TimeDepositR2dbcRepository;
import org.ikigaidigital.infrastructure.output.persistence.row.TimeDepositWithdrawalRow;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/**
 * Implements the read-side port with a single LEFT JOIN query.
 */
@Component
@RequiredArgsConstructor
public class TimeDepositQueryPersistenceAdapter implements TimeDepositQueryRepository {

    private final TimeDepositR2dbcRepository r2dbcRepository;
    private final TimeDepositRowAggregator aggregator;

    @Override
    public Flux<TimeDepositWithWithdrawals> findAllWithWithdrawals() {
        return r2dbcRepository.findAllWithWithdrawals()
                // Rows are ordered by deposit id, so each deposit's rows are consecutive. Grouping them while
                // streaming keeps only one deposit's rows in memory at a time.
                .bufferUntilChanged(TimeDepositWithdrawalRow::timeDepositId)
                .map(aggregator::aggregate);
    }
}
