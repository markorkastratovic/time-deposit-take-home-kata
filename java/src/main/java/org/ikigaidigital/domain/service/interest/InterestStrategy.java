package org.ikigaidigital.domain.service.interest;

import org.ikigaidigital.domain.model.TimeDeposit;

/**
 * Calculates the monthly interest of one plan type. Each plan owns its full eligibility rules (including the
 * 30-day rule), so a future plan can define different ones.
 * To add a plan: implement this interface (usually by extending {@link MonthlyRateInterestStrategy}) and register
 * it with the TimeDepositCalculator; the calculator itself does not change.
 */
public interface InterestStrategy {

    /**
     * The plan type this strategy handles, matched exactly and case-sensitively against TimeDeposit.getPlanType().
     */
    String planType();

    /**
     * The unrounded monthly interest for the deposit; 0 when the deposit earns no interest.
     */
    double calculateMonthlyInterest(TimeDeposit deposit);
}
