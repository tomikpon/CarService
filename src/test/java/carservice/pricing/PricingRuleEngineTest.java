package carservice.pricing;

import carservice.domain.RepairOrder;
import carservice.domain.enumerate.OrderPriority;
import carservice.domain.enumerate.OrderStatus;
import carservice.exception.DomainException;
import carservice.pricing.rule.UrgentSurchargeRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static carservice.Fixtures.assertAmount;
import static carservice.Fixtures.client;
import static carservice.Fixtures.corporateClient;
import static carservice.Fixtures.order;
import static carservice.Fixtures.productRules;
import static carservice.Fixtures.standardOrder;
import static carservice.Fixtures.task;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PricingRuleEngineTest {

    private static final PricingRule ADD_TEN_TO_LABOR =
            (order, current) -> new PriceBreakdown(current.parts(), current.labor().add(BigDecimal.TEN));
    private static final PricingRule DOUBLE_LABOR =
            (order, current) -> new PriceBreakdown(current.parts(), current.labor().multiply(BigDecimal.TWO));

    @Test
    @DisplayName("Given a null rule list When the engine is created Then a domain error is raised")
    void nullRuleListIsRejected() {
        Executable creation = () -> new PricingRuleEngine(null);

        DomainException error = assertThrows(DomainException.class, creation);

        assertEquals("Pricing rules must not be null", error.getMessage());
    }

    @Test
    @DisplayName("Given a rule list containing null When the engine is created Then a domain error is raised")
    void nullRuleInListIsRejected() {
        List<PricingRule> rules = Arrays.asList(new UrgentSurchargeRule(), null);

        DomainException error = assertThrows(DomainException.class, () -> new PricingRuleEngine(rules));

        assertEquals("Pricing rules must not contain null", error.getMessage());
    }

    @Test
    @DisplayName("Given an engine When a null order is priced Then a domain error is raised")
    void nullOrderIsRejected() {
        PricingRuleEngine engine = new PricingRuleEngine(productRules());

        DomainException error = assertThrows(DomainException.class, () -> engine.calculate(null));

        assertEquals("Order to price must not be null", error.getMessage());
    }

    @Test
    @DisplayName("Given a rule that returns null When an order is priced Then a domain error is raised")
    void ruleReturningNullIsRejected() {
        PricingRuleEngine engine = new PricingRuleEngine(List.of((order, current) -> null));
        RepairOrder order = standardOrder(OrderPriority.NORMAL, client());

        DomainException error = assertThrows(DomainException.class, () -> engine.calculate(order));

        assertEquals("Pricing rule returned no price for order O-1", error.getMessage());
    }

    @Test
    @DisplayName("Given an engine without rules When an order is priced Then the result is the base price at scale 2")
    void emptyRuleListGivesBasePrice() {
        PricingRuleEngine engine = new PricingRuleEngine(List.of());
        RepairOrder order = order();
        order.addTask(task("T-1", "250", "140"));

        PriceResult result = engine.calculate(order);

        assertEquals(new PriceResult(new BigDecimal("250.00"), new BigDecimal("140.00"), new BigDecimal("390.00")), result);
    }

    @Test
    @DisplayName("Given add-ten then double rules When an order is priced Then rules run in list order")
    void rulesRunInListOrder() {
        RepairOrder order = standardOrder(OrderPriority.NORMAL, client());

        PriceResult addThenDouble = new PricingRuleEngine(List.of(ADD_TEN_TO_LABOR, DOUBLE_LABOR)).calculate(order);
        PriceResult doubleThenAdd = new PricingRuleEngine(List.of(DOUBLE_LABOR, ADD_TEN_TO_LABOR)).calculate(order);

        assertEquals(new BigDecimal("300.00"), addThenDouble.labor());
        assertEquals(new BigDecimal("290.00"), doubleThenAdd.labor());
    }

    @Test
    @DisplayName("Given an engine built from a mutable list When the list is changed afterwards Then the engine keeps the original rules")
    void engineCopiesRuleList() {
        List<PricingRule> rules = new ArrayList<>(List.of(ADD_TEN_TO_LABOR));
        PricingRuleEngine engine = new PricingRuleEngine(rules);
        rules.add(DOUBLE_LABOR);

        PriceResult result = engine.calculate(standardOrder(OrderPriority.NORMAL, client()));

        assertEquals(new BigDecimal("150.00"), result.labor());
    }

    @Test
    @DisplayName("Given an urgent corporate order When it is priced Then status, tasks, base sums and history are unchanged")
    void engineDoesNotMutateOrder() {
        RepairOrder order = standardOrder(OrderPriority.URGENT, corporateClient("20", "10"));
        int eventsBefore = order.getHistory().size();

        new PricingRuleEngine(productRules()).calculate(order);

        assertEquals(OrderStatus.CREATED, order.getStatus());
        assertEquals(2, order.getTasks().size());
        assertAmount("250.00", order.getBaseParts());
        assertAmount("140.00", order.getBaseLabor());
        assertEquals(eventsBefore, order.getHistory().size());
    }

    @Test
    @DisplayName("Given one engine and two orders When they are priced in turns Then each order gets an equal result every time")
    void engineIsRepeatableAndStateless() {
        PricingRuleEngine engine = new PricingRuleEngine(productRules());
        RepairOrder urgent = standardOrder(OrderPriority.URGENT, client());
        RepairOrder corporate = standardOrder(OrderPriority.NORMAL, corporateClient("20", "10"));

        PriceResult first = engine.calculate(urgent);
        engine.calculate(corporate);
        PriceResult second = engine.calculate(urgent);

        assertEquals(first, second);
        assertEquals(new BigDecimal("418.00"), second.total());
    }

    @ParameterizedTest
    @CsvSource({
            "10.005, 10.004, 10.01, 10.00, 20.01",
            "10.015, 0.995, 10.02, 1.00, 11.02",
            "0.005, 0.005, 0.01, 0.01, 0.02",
            "0.004, 0.004, 0.00, 0.00, 0.00"
    })
    @DisplayName("Given unrounded base amounts When an order is priced without rules Then parts and labor round HALF_UP once and the total is their rounded sum")
    void roundsHalfUpAndSumsRoundedParts(String parts, String labor,
                                         String expectedParts, String expectedLabor, String expectedTotal) {
        RepairOrder order = order();
        order.addTask(task("T-1", parts, labor));

        PriceResult result = new PricingRuleEngine(List.of()).calculate(order);

        assertEquals(new PriceResult(new BigDecimal(expectedParts), new BigDecimal(expectedLabor),
                new BigDecimal(expectedTotal)), result);
    }

    @Test
    @DisplayName("Given two rules that each add 0.05 percent to labor When 10.00 of labor is priced Then rounding happens once at the end")
    void keepsFullPrecisionBetweenRules() {
        PricingRule addHalfPermille = (order, current) ->
                new PriceBreakdown(current.parts(), current.labor().multiply(new BigDecimal("1.0005")));
        RepairOrder order = order();
        order.addTask(task("T-1", "0", "10.00"));

        PriceResult result = new PricingRuleEngine(List.of(addHalfPermille, addHalfPermille)).calculate(order);

        assertEquals(new BigDecimal("10.01"), result.labor());
    }
}
