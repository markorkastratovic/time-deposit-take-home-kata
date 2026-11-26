package org.ikigaidigital.infrastructure.config;

import org.ikigaidigital.application.input.commandhandler.UpdateAllBalancesHandler;
import org.ikigaidigital.application.input.queryhandler.GetAllTimeDepositsHandler;
import org.ikigaidigital.application.output.repository.TimeDepositQueryRepository;
import org.ikigaidigital.application.output.repository.TimeDepositRepository;
import org.ikigaidigital.application.output.transaction.TransactionRunner;
import org.ikigaidigital.domain.service.TimeDepositCalculator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers application-layer and domain classes as Spring beans, so those layers stay free of Spring annotations.
 */
@Configuration
public class ApplicationConfig {

    @Bean
    public TimeDepositCalculator timeDepositCalculator() {
        return new TimeDepositCalculator();
    }

    @Bean
    public UpdateAllBalancesHandler updateAllBalancesHandler(TimeDepositRepository timeDepositRepository,
                                                             TimeDepositCalculator timeDepositCalculator,
                                                             TransactionRunner transactionRunner) {
        return new UpdateAllBalancesHandler(timeDepositRepository, timeDepositCalculator, transactionRunner);
    }

    @Bean
    public GetAllTimeDepositsHandler getAllTimeDepositsHandler(TimeDepositQueryRepository timeDepositQueryRepository) {
        return new GetAllTimeDepositsHandler(timeDepositQueryRepository);
    }
}
