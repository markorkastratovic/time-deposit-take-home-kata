package org.ikigaidigital.domain.service;

import org.ikigaidigital.domain.model.TimeDeposit;
import org.ikigaidigital.domain.service.interest.BasicInterestStrategy;
import org.ikigaidigital.domain.service.interest.InterestStrategy;
import org.ikigaidigital.domain.service.interest.MonthlyRateInterestStrategy;
import org.ikigaidigital.domain.service.interest.PremiumInterestStrategy;
import org.ikigaidigital.domain.service.interest.StudentInterestStrategy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Applies one month of interest to time deposits, delegating the interest of each plan type to its
 * {@link InterestStrategy}. Behavior is identical to the original implementation (pinned by TimeDepositCalculatorTest).
 */
public class TimeDepositCalculator {

    private final Map<String, InterestStrategy> interestStrategies;

    /**
     * Default plans: basic, student, premium. Kept so {@code new TimeDepositCalculator()} works as before.
     */
    public TimeDepositCalculator() {
        this(List.of(new BasicInterestStrategy(), new StudentInterestStrategy(), new PremiumInterestStrategy()));
    }

    /**
     * @throws IllegalStateException if two strategies handle the same plan type
     */
    public TimeDepositCalculator(List<InterestStrategy> interestStrategies) {
        this.interestStrategies = interestStrategies.stream()
                .collect(Collectors.toUnmodifiableMap(InterestStrategy::planType, Function.identity()));
    }

    public void updateBalance(List<TimeDeposit> xs) {
        xs.forEach(deposit ->
                deposit.setBalance(deposit.getBalance() + roundToCents(monthlyInterest(deposit))));
    }

    private double monthlyInterest(TimeDeposit deposit) {
        if (deposit.getPlanType() == null) {
            // Legacy behavior kept on purpose (pinned by a test): the original code compared the plan type only
            // after the 30-day check, so a null plan type failed only for deposits older than 30 days.
            if (deposit.getDays() > MonthlyRateInterestStrategy.INTEREST_FREE_DAYS) {
                throw new NullPointerException("planType is null");
            }
            return 0;
        }

        InterestStrategy strategy = interestStrategies.get(deposit.getPlanType());
        // Unknown plan types earn no interest, as before.
        return strategy == null ? 0 : strategy.calculateMonthlyInterest(deposit);
    }

    private static double roundToCents(double interest) {
        return new BigDecimal(interest).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
