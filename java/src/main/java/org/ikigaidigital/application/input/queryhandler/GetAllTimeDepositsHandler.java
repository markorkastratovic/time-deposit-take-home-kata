package org.ikigaidigital.application.input.queryhandler;

import lombok.RequiredArgsConstructor;
import org.ikigaidigital.application.input.query.GetAllTimeDeposits;
import org.ikigaidigital.application.input.query.TimeDepositWithWithdrawals;
import org.ikigaidigital.application.output.repository.TimeDepositQueryRepository;
import reactor.core.publisher.Flux;

/**
 * Use case: list all time deposits with their withdrawals.
 * Plain class with no Spring annotations; it is registered as a bean in infrastructure/config.
 */
@RequiredArgsConstructor
public class GetAllTimeDepositsHandler {

    private final TimeDepositQueryRepository timeDepositQueryRepository;

    public Flux<TimeDepositWithWithdrawals> handle(GetAllTimeDeposits query) {
        return timeDepositQueryRepository.findAllWithWithdrawals();
    }
}
