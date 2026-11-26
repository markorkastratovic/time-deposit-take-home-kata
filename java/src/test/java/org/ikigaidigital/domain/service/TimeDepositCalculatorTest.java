package org.ikigaidigital.domain.service;

import org.ikigaidigital.domain.model.TimeDeposit;
import org.ikigaidigital.domain.service.interest.BasicInterestStrategy;
import org.ikigaidigital.domain.service.interest.InterestStrategy;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Characterization tests: they pin down the CURRENT behavior of TimeDepositCalculator.updateBalance,
 * which must stay unchanged when the interest logic is refactored. Expected values were computed with the
 * calculator's exact double arithmetic, including the quirks (see Rounding).
 * <p>
 * Monthly interest on a 1000.00 balance: basic 1% / 12 = 0.83, student 3% / 12 = 2.50, premium 5% / 12 = 4.17.
 */
class TimeDepositCalculatorTest {

    private final TimeDepositCalculator calculator = new TimeDepositCalculator();

    private double balanceAfterUpdate(String planType, double balance, int days) {
        TimeDeposit deposit = new TimeDeposit(1, planType, balance, days);
        calculator.updateBalance(List.of(deposit));
        return deposit.getBalance();
    }

    @Nested
    class FirstThirtyDays {

        @ParameterizedTest(name = "{0}, {1} days -> no interest")
        @CsvSource({
                "basic, -1", "basic, 0", "basic, 1", "basic, 29", "basic, 30",
                "student, -1", "student, 0", "student, 1", "student, 29", "student, 30",
                "premium, -1", "premium, 0", "premium, 1", "premium, 29", "premium, 30"
        })
        void noPlanEarnsInterestUpToAndIncludingDay30(String planType, int days) {
            assertThat(balanceAfterUpdate(planType, 1000.00, days)).isEqualTo(1000.00);
        }
    }

    @Nested
    class BasicPlan {

        @ParameterizedTest(name = "{0} days -> 1% / 12")
        @ValueSource(ints = {31, 44, 45, 46, 365, 366, 367, 10_000})
        void earnsOnePercentPerYearMonthlyFromDay31WithoutUpperLimit(int days) {
            assertThat(balanceAfterUpdate("basic", 1000.00, days)).isEqualTo(1000.83);
        }

        @Test
        void largeBalance() {
            assertThat(balanceAfterUpdate("basic", 1234567.00, 45)).isEqualTo(1235595.81);
        }
    }

    @Nested
    class StudentPlan {

        @ParameterizedTest(name = "{0} days -> 3% / 12")
        @ValueSource(ints = {31, 44, 45, 46, 364, 365})
        void earnsThreePercentPerYearMonthlyFromDay31ToDay365(int days) {
            assertThat(balanceAfterUpdate("student", 1000.00, days)).isEqualTo(1002.50);
        }

        @ParameterizedTest(name = "{0} days -> no interest")
        @ValueSource(ints = {366, 367, 10_000})
        void earnsNoInterestAfterOneYear(int days) {
            assertThat(balanceAfterUpdate("student", 1000.00, days)).isEqualTo(1000.00);
        }

        @Test
        void largeBalance() {
            assertThat(balanceAfterUpdate("student", 1234567.00, 100)).isEqualTo(1237653.42);
        }
    }

    @Nested
    class PremiumPlan {

        @ParameterizedTest(name = "{0} days -> no interest")
        @ValueSource(ints = {31, 44, 45})
        void earnsNoInterestUpToAndIncludingDay45(int days) {
            assertThat(balanceAfterUpdate("premium", 1000.00, days)).isEqualTo(1000.00);
        }

        @ParameterizedTest(name = "{0} days -> 5% / 12")
        @ValueSource(ints = {46, 47, 365, 366, 367, 10_000})
        void earnsFivePercentPerYearMonthlyFromDay46WithoutUpperLimit(int days) {
            assertThat(balanceAfterUpdate("premium", 1000.00, days)).isEqualTo(1004.17);
        }

        @Test
        void largeBalance() {
            assertThat(balanceAfterUpdate("premium", 1234567.00, 100)).isEqualTo(1239711.03);
        }
    }

    @Nested
    class UnknownPlanTypes {

        // Plan types are matched exactly and case-sensitively; anything else silently earns no interest.
        @ParameterizedTest(name = "\"{0}\" -> no interest")
        @ValueSource(strings = {"gold", "Basic", "STUDENT", "Premium", " basic", "basic ", ""})
        void earnNoInterest(String planType) {
            assertThat(balanceAfterUpdate(planType, 1000.00, 100)).isEqualTo(1000.00);
        }

        @Test
        void nullPlanTypeIsIgnoredWithinTheFirst30Days() {
            assertThat(balanceAfterUpdate(null, 1000.00, 30)).isEqualTo(1000.00);
        }

        @Test
        void nullPlanTypeThrowsAfterDay30() {
            assertThatThrownBy(() -> balanceAfterUpdate(null, 1000.00, 31))
                    .isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    class Rounding {

        // Interest is rounded HALF_UP to 2 decimals, but from its exact binary double value.
        @ParameterizedTest(name = "{0}, balance {1} -> {2}")
        @CsvSource({
                "basic,   6.00, 6.01",   // 0.005 (binary 0.00500..01) -> rounds up to 0.01
                "premium, 1.20, 1.21",   // 0.005 (binary 0.00500..01) -> rounds up to 0.01
                "basic,   3.00, 3.00",   // 0.0025 -> rounds down to 0.00
                "student, 6.00, 6.01",   // 0.015 is binary 0.01499..94 -> rounds DOWN to 0.01, not 0.02
                "student, 3.00, 3.01",   // 0.0075 -> rounds up to 0.01
                "premium, 6.00, 6.03",   // 0.025 (binary 0.02500..05) -> rounds up to 0.03
                "basic,   0.01, 0.01",   // interest far below half a cent -> nothing
                "premium, 0.60, 0.60"    // 0.0025 -> nothing
        })
        void roundsInterestHalfUpToCents(String planType, double balance, double expected) {
            assertThat(balanceAfterUpdate(planType, balance, 100)).isEqualTo(expected);
        }
    }

    @Nested
    class BalanceEdgeCases {

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"basic", "student", "premium"})
        void zeroBalanceStaysZero(String planType) {
            assertThat(balanceAfterUpdate(planType, 0.00, 100)).isEqualTo(0.00);
        }

        // Not validated: a negative balance earns negative interest.
        @ParameterizedTest(name = "{0}, -1000.00 -> {1}")
        @CsvSource({"basic, -1000.83", "student, -1002.50", "premium, -1004.17"})
        void negativeBalanceEarnsNegativeInterest(String planType, double expected) {
            assertThat(balanceAfterUpdate(planType, -1000.00, 100)).isEqualTo(expected);
        }

        @Test
        void nullBalanceThrowsEvenWithoutInterest() {
            assertThatThrownBy(() -> balanceAfterUpdate("basic", null, 10))
                    .isInstanceOf(NullPointerException.class);
        }

        private double balanceAfterUpdate(String planType, Double balance, int days) {
            TimeDeposit deposit = new TimeDeposit(1, planType, balance, days);
            calculator.updateBalance(List.of(deposit));
            return deposit.getBalance();
        }
    }

    @Nested
    class Lists {

        @Test
        void updatesEveryDepositIndependently() {
            List<TimeDeposit> deposits = List.of(
                    new TimeDeposit(1, "basic", 1000.00, 31),
                    new TimeDeposit(2, "student", 1000.00, 366),
                    new TimeDeposit(3, "premium", 1000.00, 46),
                    new TimeDeposit(4, "gold", 1000.00, 100),
                    new TimeDeposit(5, "premium", 1000.00, 30));

            calculator.updateBalance(deposits);

            assertThat(deposits).extracting(TimeDeposit::getBalance)
                    .containsExactly(1000.83, 1000.00, 1004.17, 1000.00, 1000.00);
        }

        @Test
        void changesOnlyTheBalance() {
            TimeDeposit deposit = new TimeDeposit(7, "premium", 1000.00, 46);

            calculator.updateBalance(List.of(deposit));

            assertThat(deposit.getId()).isEqualTo(7);
            assertThat(deposit.getPlanType()).isEqualTo("premium");
            assertThat(deposit.getDays()).isEqualTo(46);
        }

        @Test
        void keepsListOrderAndSize() {
            List<TimeDeposit> deposits = new ArrayList<>(List.of(
                    new TimeDeposit(2, "basic", 1000.00, 31),
                    new TimeDeposit(1, "basic", 1000.00, 31)));

            calculator.updateBalance(deposits);

            assertThat(deposits).extracting(TimeDeposit::getId).containsExactly(2, 1);
        }

        @Test
        void appliesOneMonthPerCall() {
            TimeDeposit deposit = new TimeDeposit(1, "basic", 1000.00, 31);

            calculator.updateBalance(List.of(deposit));
            calculator.updateBalance(List.of(deposit));

            // 1000.00 -> 1000.83 -> 1001.66: each call compounds on the new balance.
            // Quirk: only the interest is rounded; the balance is plain double addition, so 1000.83 + 0.83 is
            // 1001.6600000000001. Persistence hides this (NUMERIC(19,2) rounds to cents on save).
            assertThat(deposit.getBalance()).isEqualTo(1001.6600000000001);
        }

        @Test
        void emptyListIsANoOp() {
            assertThatNoException().isThrownBy(() -> calculator.updateBalance(List.of()));
        }
    }

    @Nested
    class Extensibility {

        /** A future plan: 12% per year, no 30-day rule. */
        private final InterestStrategy gold = new InterestStrategy() {
            @Override
            public String planType() {
                return "gold";
            }

            @Override
            public double calculateMonthlyInterest(TimeDeposit deposit) {
                return deposit.getBalance() * 0.12 / 12;
            }
        };

        @Test
        void newPlanIsAddedWithoutChangingTheCalculator() {
            TimeDepositCalculator withGold = new TimeDepositCalculator(List.of(new BasicInterestStrategy(), gold));
            List<TimeDeposit> deposits = List.of(
                    new TimeDeposit(1, "gold", 1000.00, 10),
                    new TimeDeposit(2, "basic", 1000.00, 31),
                    new TimeDeposit(3, "premium", 1000.00, 46)); // not registered -> no interest

            withGold.updateBalance(deposits);

            assertThat(deposits).extracting(TimeDeposit::getBalance).containsExactly(1010.00, 1000.83, 1000.00);
        }

        @Test
        void twoStrategiesForTheSamePlanTypeAreRejected() {
            assertThatThrownBy(() -> new TimeDepositCalculator(
                    List.of(new BasicInterestStrategy(), new BasicInterestStrategy())))
                    .isInstanceOf(IllegalStateException.class);
        }
    }
}
