package org.ikigaidigital.domain.service.interest;

/**
 * Basic plan: 1% per year, paid monthly, after the first 30 days.
 */
public class BasicInterestStrategy extends MonthlyRateInterestStrategy {

    public BasicInterestStrategy() {
        super("basic", 0.01);
    }
}
