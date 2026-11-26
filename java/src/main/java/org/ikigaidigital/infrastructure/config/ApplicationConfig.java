package org.ikigaidigital.infrastructure.config;

import org.ikigaidigital.application.input.commandhandler.UpdateAllBalancesHandler;
import org.ikigaidigital.application.input.queryhandler.GetAllTimeDepositsHandler;
import org.ikigaidigital.application.output.repository.TimeDepositQueryRepository;
import org.ikigaidigital.application.output.repository.TimeDepositRepository;
import org.ikigaidigital.application.output.transaction.TransactionRunner;
import org.ikigaidigital.domain.service.TimeDepositCalculator;
import org.ikigaidigital.domain.service.interest.BasicInterestStrategy;
import org.ikigaidigital.domain.service.interest.InterestStrategy;
import org.ikigaidigital.domain.service.interest.PremiumInterestStrategy;
import org.ikigaidigital.domain.service.interest.StudentInterestStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Registers application-layer and domain classes as Spring beans, so those layers stay free of Spring annotations.
 */
@Configuration
public class ApplicationConfig {

    // Interest strategies, one per plan type. A new plan = a new InterestStrategy bean here; the calculator
    // receives all of them and does not change.
    @Bean
    public BasicInterestStrategy basicInterestStrategy() {
        return new BasicInterestStrategy();
    }

    @Bean
    public StudentInterestStrategy studentInterestStrategy() {
        return new StudentInterestStrategy();
    }

    @Bean
    public PremiumInterestStrategy premiumInterestStrategy() {
        return new PremiumInterestStrategy();
    }

    @Bean
    public TimeDepositCalculator timeDepositCalculator(List<InterestStrategy> interestStrategies) {
        return new TimeDepositCalculator(interestStrategies);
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
