package org.ikigaidigital.domain.service.interest;

import org.ikigaidigital.domain.model.TimeDeposit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The strategies return the UNROUNDED monthly interest; rounding is the calculator's job.
 * Full edge-case coverage of the resulting balances lives in TimeDepositCalculatorTest.
 */
class InterestStrategiesTest {

    private static double interest(InterestStrategy strategy, int days) {
        return strategy.calculateMonthlyInterest(new TimeDeposit(1, strategy.planType(), 1200.00, days));
    }

    @Test
    void planTypes() {
        assertThat(new BasicInterestStrategy().planType()).isEqualTo("basic");
        assertThat(new StudentInterestStrategy().planType()).isEqualTo("student");
        assertThat(new PremiumInterestStrategy().planType()).isEqualTo("premium");
    }

    // Monthly interest on 1200.00: basic 1.00, student 3.00, premium 5.00
    @ParameterizedTest(name = "basic, {0} days -> {1}")
    @CsvSource({"30, 0.0", "31, 1.0", "366, 1.0"})
    void basic(int days, double expected) {
        assertThat(interest(new BasicInterestStrategy(), days)).isEqualTo(expected);
    }

    @ParameterizedTest(name = "student, {0} days -> {1}")
    @CsvSource({"30, 0.0", "31, 3.0", "365, 3.0", "366, 0.0"})
    void student(int days, double expected) {
        assertThat(interest(new StudentInterestStrategy(), days)).isEqualTo(expected);
    }

    @ParameterizedTest(name = "premium, {0} days -> {1}")
    @CsvSource({"30, 0.0", "45, 0.0", "46, 5.0", "366, 5.0"})
    void premium(int days, double expected) {
        assertThat(interest(new PremiumInterestStrategy(), days)).isEqualTo(expected);
    }

    @Test
    void returnsUnroundedInterest() {
        double interest = new BasicInterestStrategy()
                .calculateMonthlyInterest(new TimeDeposit(1, "basic", 1000.00, 31));

        assertThat(interest).isEqualTo(1000.00 * 0.01 / 12); // 0.8333...
    }
}
