package carservice.pricing;

import carservice.domain.RepairOrder;
import carservice.domain.enumerate.OrderPriority;
import carservice.exception.DomainException;
import carservice.pricing.rule.CorporateDiscountRule;
import carservice.pricing.rule.MinimumPriceRule;
import carservice.pricing.rule.UrgentSurchargeRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static carservice.Fixtures.assertAmount;
import static carservice.Fixtures.client;
import static carservice.Fixtures.corporateClient;
import static carservice.Fixtures.order;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PricingRulesTest {

    @Test
    @DisplayName("Given an urgent order When the urgent surcharge applies Then labor is multiplied by 1.20 and parts are untouched")
    void urgentSurchargeRaisesLabor() {
        RepairOrder order = order("O-1", OrderPriority.URGENT, client());

        PriceBreakdown result = new UrgentSurchargeRule().apply(order, breakdown("250.00", "140.00"));

        assertAmount("250.00", result.parts());
        assertAmount("168.00", result.labor());
    }

    @Test
    @DisplayName("Given a normal order When the urgent surcharge applies Then the breakdown is unchanged")
    void urgentSurchargeIgnoresNormalOrder() {
        RepairOrder order = order("O-1", OrderPriority.NORMAL, client());

        PriceBreakdown result = new UrgentSurchargeRule().apply(order, breakdown("250.00", "140.00"));

        assertAmount("250.00", result.parts());
        assertAmount("140.00", result.labor());
    }

    @Test
    @DisplayName("Given an urgent order and a current labor that differs from the base When the surcharge applies Then it multiplies the current labor")
    void urgentSurchargeUsesCurrentLabor() {
        RepairOrder order = order("O-1", OrderPriority.URGENT, client());

        PriceBreakdown result = new UrgentSurchargeRule().apply(order, breakdown("0", "33.33"));

        assertAmount("39.996", result.labor());
    }

    @ParameterizedTest
    @CsvSource({
            "20, 10, 250.00, 140.00, 225.00, 112.00",
            "0, 0, 250.00, 140.00, 250.00, 140.00",
            "100, 100, 250.00, 140.00, 0, 0",
            "12.5, 33.3, 100.00, 100.00, 66.70, 87.50",
            "15, 0, 0.01, 0.01, 0.01, 0.0085"
    })
    @DisplayName("Given a corporate owner When the corporate discount applies Then parts and labor are reduced by their own percentages at full precision")
    void corporateDiscountReducesPartsAndLabor(String laborPercent, String partsPercent, String parts, String labor,
                                               String expectedParts, String expectedLabor) {
        RepairOrder order = order("O-1", OrderPriority.NORMAL, corporateClient(laborPercent, partsPercent));

        PriceBreakdown result = new CorporateDiscountRule().apply(order, breakdown(parts, labor));

        assertAmount(expectedParts, result.parts());
        assertAmount(expectedLabor, result.labor());
    }

    @Test
    @DisplayName("Given a plain client owner When the corporate discount applies Then the breakdown is unchanged")
    void corporateDiscountIgnoresPlainClient() {
        RepairOrder order = order("O-1", OrderPriority.NORMAL, client());

        PriceBreakdown result = new CorporateDiscountRule().apply(order, breakdown("250.00", "140.00"));

        assertAmount("250.00", result.parts());
        assertAmount("140.00", result.labor());
    }

    @ParameterizedTest
    @CsvSource({
            "30.00, 20.00, 30.00, 70.00",
            "0, 0, 0, 100.00",
            "60.00, 39.99, 60.00, 40.00",
            "60.00, 40.00, 60.00, 40.00",
            "250.00, 140.00, 250.00, 140.00"
    })
    @DisplayName("Given a breakdown around the 100.00 default minimum When the minimum rule applies Then any shortfall is added to labor only")
    void minimumTopsUpLabor(String parts, String labor, String expectedParts, String expectedLabor) {
        RepairOrder order = order("O-1", OrderPriority.NORMAL, client());

        PriceBreakdown result = new MinimumPriceRule().apply(order, breakdown(parts, labor));

        assertAmount(expectedParts, result.parts());
        assertAmount(expectedLabor, result.labor());
    }

    @Test
    @DisplayName("Given a custom minimum of 50.00 When the minimum rule applies to 10.00 plus 10.00 Then labor is topped up to 40.00")
    void minimumUsesConfiguredValue() {
        RepairOrder order = order("O-1", OrderPriority.NORMAL, client());

        PriceBreakdown result = new MinimumPriceRule(new BigDecimal("50.00")).apply(order, breakdown("10.00", "10.00"));

        assertAmount("10.00", result.parts());
        assertAmount("40.00", result.labor());
    }

    @ParameterizedTest
    @CsvSource(value = {"NULL", "-0.01"}, nullValues = "NULL")
    @DisplayName("Given a null or negative minimum When the minimum rule is created Then a domain error is raised")
    void minimumRejectsInvalidValue(BigDecimal minimum) {
        Executable creation = () -> new MinimumPriceRule(minimum);

        DomainException error = assertThrows(DomainException.class, creation);

        assertEquals("Minimum price must not be null or negative", error.getMessage());
    }

    @Test
    @DisplayName("Given a null amount When a price breakdown is created Then a domain error is raised")
    void breakdownRejectsNullAmounts() {
        Executable creation = () -> new PriceBreakdown(BigDecimal.ONE, null);

        DomainException error = assertThrows(DomainException.class, creation);

        assertEquals("Price breakdown parts and labor must not be null", error.getMessage());
    }

    private static PriceBreakdown breakdown(String parts, String labor) {
        return new PriceBreakdown(new BigDecimal(parts), new BigDecimal(labor));
    }
}
