package carservice.pricing;

import carservice.domain.Client;
import carservice.domain.RepairOrder;
import carservice.domain.enumerate.OrderPriority;
import carservice.pricing.rule.CorporateDiscountRule;
import carservice.pricing.rule.MinimumPriceRule;
import carservice.pricing.rule.UrgentSurchargeRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

import static carservice.Fixtures.client;
import static carservice.Fixtures.corporateClient;
import static carservice.Fixtures.order;
import static carservice.Fixtures.productRules;
import static carservice.Fixtures.standardOrder;
import static carservice.Fixtures.task;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class PricingCombinationTest {

    static Stream<Arguments> productPrices() {
        return Stream.of(
                Arguments.of(OrderPriority.NORMAL, client(), "250.00", "140.00", "390.00"),
                Arguments.of(OrderPriority.URGENT, client(), "250.00", "168.00", "418.00"),
                Arguments.of(OrderPriority.NORMAL, corporateClient("20", "10"), "225.00", "112.00", "337.00"),
                Arguments.of(OrderPriority.URGENT, corporateClient("20", "10"), "225.00", "134.40", "359.40"));
    }

    @ParameterizedTest(name = "{0} for {1}")
    @MethodSource("productPrices")
    @DisplayName("Given the standard order of 250.00 parts and 140.00 labor When it is priced with the product rules Then the result matches the hand-computed price")
    void productRulesPriceStandardOrder(OrderPriority priority, Client owner,
                                        String parts, String labor, String total) {
        RepairOrder order = standardOrder(priority, owner);

        PriceResult result = new PricingRuleEngine(productRules()).calculate(order);

        assertEquals(new PriceResult(new BigDecimal(parts), new BigDecimal(labor), new BigDecimal(total)), result);
    }

    @Test
    @DisplayName("Given an urgent corporate order below the minimum When it is priced with the product rules Then the minimum is applied after surcharge and discount")
    void minimumAppliesAfterSurchargeAndDiscount() {
        RepairOrder order = smallCorporateOrder(OrderPriority.URGENT);

        PriceResult result = new PricingRuleEngine(productRules()).calculate(order);

        assertEquals(new PriceResult(new BigDecimal("27.00"), new BigDecimal("73.00"), new BigDecimal("100.00")), result);
    }

    @Test
    @DisplayName("Given a corporate order below the minimum When the minimum runs before the discount instead of after Then the total differs and drops below the minimum")
    void minimumBeforeDiscountGivesDifferentTotal() {
        RepairOrder order = smallCorporateOrder(OrderPriority.NORMAL);
        List<PricingRule> minimumLast = List.of(new UrgentSurchargeRule(), new CorporateDiscountRule(), new MinimumPriceRule());
        List<PricingRule> minimumFirst = List.of(new UrgentSurchargeRule(), new MinimumPriceRule(), new CorporateDiscountRule());

        PriceResult last = new PricingRuleEngine(minimumLast).calculate(order);
        PriceResult first = new PricingRuleEngine(minimumFirst).calculate(order);

        assertEquals(new BigDecimal("100.00"), last.total());
        assertEquals(new BigDecimal("83.00"), first.total());
        assertNotEquals(last.total(), first.total());
    }

    @Test
    @DisplayName("Given an urgent corporate order When surcharge and discount swap places Then the price is the same because multiplications commute")
    void multiplicativeRulesCommute() {
        RepairOrder order = standardOrder(OrderPriority.URGENT, corporateClient("20", "10"));
        List<PricingRule> surchargeFirst = List.of(new UrgentSurchargeRule(), new CorporateDiscountRule());
        List<PricingRule> discountFirst = List.of(new CorporateDiscountRule(), new UrgentSurchargeRule());

        PriceResult a = new PricingRuleEngine(surchargeFirst).calculate(order);
        PriceResult b = new PricingRuleEngine(discountFirst).calculate(order);

        assertEquals(a, b);
    }

    @Test
    @DisplayName("Given a test-only flat fee rule placed before the minimum When a corporate order is priced Then the engine applies it without any engine change")
    void customRulePlugsIntoEngine() {
        RepairOrder order = standardOrder(OrderPriority.NORMAL, corporateClient("20", "10"));
        List<PricingRule> rules = List.of(new UrgentSurchargeRule(), new CorporateDiscountRule(), new FlatFeeRule(), new MinimumPriceRule());

        PriceResult result = new PricingRuleEngine(rules).calculate(order);

        assertEquals(new PriceResult(new BigDecimal("225.00"), new BigDecimal("122.00"), new BigDecimal("347.00")), result);
    }

    @Test
    @DisplayName("Given a small plain order When the flat fee pushes it over the minimum Then no top-up is added")
    void customRuleCountsTowardsMinimum() {
        RepairOrder order = order();
        order.addTask(task("T-1", "50.00", "45.00"));
        List<PricingRule> rules = List.of(new FlatFeeRule(), new MinimumPriceRule());

        PriceResult result = new PricingRuleEngine(rules).calculate(order);

        assertEquals(new BigDecimal("105.00"), result.total());
    }

    private static RepairOrder smallCorporateOrder(OrderPriority priority) {
        RepairOrder order = order("O-1", priority, corporateClient("20", "10"));
        order.addTask(task("T-1", "30.00", "50.00"));
        return order;
    }
}
