package org.ikigaidigital.application.input.queryhandler;

import org.ikigaidigital.application.input.query.GetAllTimeDeposits;
import org.ikigaidigital.application.input.query.TimeDepositWithWithdrawals;
import org.ikigaidigital.application.output.repository.TimeDepositQueryRepository;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GetAllTimeDepositsHandlerTest {

    private final TimeDepositQueryRepository repository = mock(TimeDepositQueryRepository.class);
    private final GetAllTimeDepositsHandler handler = new GetAllTimeDepositsHandler(repository);

    @Test
    void returnsAllTimeDepositsFromTheReadPortInOrder() {
        TimeDepositWithWithdrawals first = new TimeDepositWithWithdrawals(1, "basic", new BigDecimal("1000.00"), 31, List.of());
        TimeDepositWithWithdrawals second = new TimeDepositWithWithdrawals(2, "premium", new BigDecimal("2000.00"), 46, List.of());
        when(repository.findAllWithWithdrawals()).thenReturn(Flux.just(first, second));

        StepVerifier.create(handler.handle(new GetAllTimeDeposits()))
                .expectNext(first, second)
                .verifyComplete();
    }

    @Test
    void returnsEmptyWhenThereAreNoTimeDeposits() {
        when(repository.findAllWithWithdrawals()).thenReturn(Flux.empty());

        StepVerifier.create(handler.handle(new GetAllTimeDeposits())).verifyComplete();
    }
}
