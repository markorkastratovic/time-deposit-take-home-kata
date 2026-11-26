package org.ikigaidigital.domain.service.interest;

import org.ikigaidigital.domain.model.TimeDeposit;

/**
 * Base for plans that pay a fixed annual rate monthly ({@code balance * annualRate / 12}) and follow the shared
 * rule that existing plans pay no interest in the first 30 days. Subclasses add their own eligibility rules.
 */
public abstract class MonthlyRateInterestStrategy implements InterestStrategy {

    /** No interest up to and including this day, for all existing plans. */
    public static final int INTEREST_FREE_DAYS = 30;

    private static final int MONTHS_PER_YEAR = 12;

    private final String planType;
    private final double annualRate;

    protected MonthlyRateInterestStrategy(String planType, double annualRate) {
        this.planType = planType;
        this.annualRate = annualRate;
    }

    @Override
    public String planType() {
        return planType;
    }

    @Override
    public double calculateMonthlyInterest(TimeDeposit deposit) {
        int days = deposit.getDays();
        if (days <= INTEREST_FREE_DAYS || !isEligible(days)) {
            return 0;
        }
        // Same expression and evaluation order as the original calculator, so the double result is bit-identical.
        return deposit.getBalance() * annualRate / MONTHS_PER_YEAR;
    }

    /**
     * Plan-specific eligibility, checked after the 30-day rule. Default: always eligible.
     */
    protected boolean isEligible(int days) {
        return true;
    }
}
