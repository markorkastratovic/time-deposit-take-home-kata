package org.ikigaidigital.domain.service.interest;

/**
 * Premium plan: 5% per year, paid monthly, starting after 45 days.
 */
public class PremiumInterestStrategy extends MonthlyRateInterestStrategy {

    /** No interest up to and including this day ("interest starts after 45 days"). */
    private static final int INTEREST_STARTS_AFTER_DAYS = 45;

    public PremiumInterestStrategy() {
        super("premium", 0.05);
    }

    @Override
    protected boolean isEligible(int days) {
        return days > INTEREST_STARTS_AFTER_DAYS;
    }
}
