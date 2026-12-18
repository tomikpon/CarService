package carservice.domain;

import carservice.domain.enumerate.OrderPriority;
import carservice.domain.enumerate.Specialization;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static carservice.Fixtures.assertAmount;
import static carservice.Fixtures.client;
import static carservice.Fixtures.complete;
import static carservice.Fixtures.corporateClient;
import static carservice.Fixtures.mechanic;
import static carservice.Fixtures.order;
import static carservice.Fixtures.standardOrder;
import static carservice.Fixtures.task;

class RepairOrderBaseSumsTest {

    @Test
    @DisplayName("Given an order without tasks When base sums are read Then parts and labor are zero")
    void emptyOrderHasZeroBaseSums() {
        RepairOrder order = order();

        var parts = order.getBaseParts();
        var labor = order.getBaseLabor();

        assertAmount("0", parts);
        assertAmount("0", labor);
    }

    @ParameterizedTest
    @CsvSource({
            "150.00, 40.00, 100.00, 100.00, 250.00, 140.00",
            "0.00, 0.00, 0.00, 0.00, 0.00, 0.00",
            "0.005, 0.004, 0.005, 0.004, 0.010, 0.008",
            "99999.99, 0.01, 0.01, 99999.99, 100000.00, 100000.00"
    })
    @DisplayName("Given an order with two tasks When base sums are read Then parts and labor are the exact unrounded sums")
    void baseSumsArePlainSums(String parts1, String labor1, String parts2, String labor2,
                              String expectedParts, String expectedLabor) {
        RepairOrder order = order();
        order.addTask(task("T-1", parts1, labor1));
        order.addTask(task("T-2", parts2, labor2));

        var parts = order.getBaseParts();
        var labor = order.getBaseLabor();

        assertAmount(expectedParts, parts);
        assertAmount(expectedLabor, labor);
    }

    @Test
    @DisplayName("Given an urgent order When base sums are read Then labor carries no urgent surcharge")
    void baseSumsIgnorePriority() {
        RepairOrder order = standardOrder(OrderPriority.URGENT, client());

        var labor = order.getBaseLabor();

        assertAmount("140.00", labor);
    }

    @Test
    @DisplayName("Given an order of a corporate client with discounts When base sums are read Then no discount is applied")
    void baseSumsIgnoreCorporateDiscounts() {
        RepairOrder order = standardOrder(OrderPriority.NORMAL, corporateClient("20", "10"));

        var parts = order.getBaseParts();
        var labor = order.getBaseLabor();

        assertAmount("250.00", parts);
        assertAmount("140.00", labor);
    }

    @Test
    @DisplayName("Given a completed order When base sums are read Then completed tasks are still counted")
    void baseSumsIncludeCompletedTasks() {
        RepairOrder order = standardOrder(OrderPriority.NORMAL, client());
        order.diagnose("Brake wear");
        order.approve();
        order.assignMechanic(mechanic("M-1", Specialization.GENERAL));
        order.startProgress();
        order.completeTask("T-1");
        order.completeTask("T-2");
        complete(order);

        var parts = order.getBaseParts();
        var labor = order.getBaseLabor();

        assertAmount("250.00", parts);
        assertAmount("140.00", labor);
    }
}
