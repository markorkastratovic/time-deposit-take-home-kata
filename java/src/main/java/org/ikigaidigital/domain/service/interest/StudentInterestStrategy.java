package org.ikigaidigital.domain.service.interest;

/**
 * Student plan: 3% per year, paid monthly, after the first 30 days and only during the first year.
 */
public class StudentInterestStrategy extends MonthlyRateInterestStrategy {

    /** Last day that still earns interest ("no interest after 1 year"). */
    private static final int LAST_INTEREST_DAY = 365;

    public StudentInterestStrategy() {
        super("student", 0.03);
    }

    @Override
    protected boolean isEligible(int days) {
        return days <= LAST_INTEREST_DAY;
    }
}
