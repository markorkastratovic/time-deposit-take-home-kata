package org.ikigaidigital.infrastructure.output.persistence.r2dbc;

import org.ikigaidigital.infrastructure.output.persistence.entity.TimeDepositEntity;
import org.ikigaidigital.infrastructure.output.persistence.row.TimeDepositWithdrawalRow;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

public interface TimeDepositR2dbcRepository extends ReactiveCrudRepository<TimeDepositEntity, Integer> {

    /**
     * Row-locks all time deposits until the surrounding transaction ends. ORDER BY id makes every transaction
     * take the locks in the same order, which avoids deadlocks between replicas.
     */
    @Query("SELECT id, plan_type, days, balance FROM time_deposits ORDER BY id FOR UPDATE")
    Flux<TimeDepositEntity> findAllForUpdate();

    /**
     * All deposits with their withdrawals in ONE query (no N+1): one flat row per deposit-withdrawal pair.
     * ORDER BY td.id keeps the rows of one deposit consecutive, which the grouping in the adapter relies on.
     */
    @Query("""
            SELECT td.id        AS time_deposit_id,
                   td.plan_type AS plan_type,
                   td.days      AS days,
                   td.balance   AS balance,
                   w.id         AS withdrawal_id,
                   w.amount     AS withdrawal_amount,
                   w.date       AS withdrawal_date
            FROM time_deposits td
                     LEFT JOIN withdrawals w ON w.time_deposit_id = td.id
            ORDER BY td.id, w.id
            """)
    Flux<TimeDepositWithdrawalRow> findAllWithWithdrawals();
}
