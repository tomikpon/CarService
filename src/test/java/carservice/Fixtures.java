package carservice;

import carservice.domain.enums.OrderPriority;
import carservice.domain.enums.OrderStatus;
import carservice.domain.enums.Specialization;
import carservice.domain.model.Car;
import carservice.domain.model.Client;
import carservice.domain.model.CorporateClient;
import carservice.domain.model.Mechanic;
import carservice.domain.model.RepairOrder;
import carservice.domain.model.ServiceTask;
import carservice.domain.pricing.CorporateDiscountRule;
import carservice.domain.pricing.MinimumPriceRule;
import carservice.domain.pricing.PricingRule;
import carservice.domain.pricing.UrgentSurchargeRule;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public final class Fixtures {

    private Fixtures() {
    }

    public static Client client() {
        return new Client("C-1", "Anna Koval", "+380501112233");
    }

    public static CorporateClient corporateClient(String laborDiscountPercent, String partsDiscountPercent) {
        return new CorporateClient("C-2", "Oleh Bondar", "+380502223344", "FleetCo",
                new BigDecimal(laborDiscountPercent), new BigDecimal(partsDiscountPercent));
    }

    public static Car car(String vin, Client owner) {
        return new Car(vin, "Volkswagen", "Golf", 2018, owner);
    }

    public static Mechanic mechanic(String id, Specialization specialization) {
        return new Mechanic(id, "Mechanic " + id, specialization);
    }

    public static ServiceTask task(String id, Specialization specialization) {
        return new ServiceTask(id, "Task " + id, new BigDecimal("10.00"), new BigDecimal("20.00"), specialization);
    }

    public static ServiceTask task(String id, String partsCost, String laborCost) {
        return new ServiceTask(id, "Task " + id, new BigDecimal(partsCost), new BigDecimal(laborCost), Specialization.GENERAL);
    }

    public static RepairOrder order() {
        return order("O-1", OrderPriority.NORMAL, client());
    }

    public static RepairOrder order(String id, OrderPriority priority, Client owner) {
        return new RepairOrder(id, car("VIN-" + id, owner), priority);
    }

    public static RepairOrder standardOrder(OrderPriority priority, Client owner) {
        RepairOrder order = order("O-1", priority, owner);
        order.addTask(task("T-1", "150.00", "40.00"));
        order.addTask(task("T-2", "100.00", "100.00"));
        return order;
    }

    public static RepairOrder orderIn(OrderStatus status) {
        return orderIn("O-1", status);
    }

    public static RepairOrder orderIn(String id, OrderStatus status) {
        RepairOrder order = order(id, OrderPriority.NORMAL, client());
        order.addTask(task("T-1", Specialization.GENERAL));
        order.assignMechanic(mechanic("M-1", Specialization.GENERAL));
        if (status == OrderStatus.CREATED) {
            return order;
        }
        order.diagnose("Brake wear");
        if (status == OrderStatus.DIAGNOSED) {
            return order;
        }
        order.approve();
        if (status == OrderStatus.APPROVED) {
            return order;
        }
        if (status == OrderStatus.CANCELLED) {
            order.cancel("Client declined");
            return order;
        }
        order.startProgress();
        if (status == OrderStatus.IN_PROGRESS) {
            return order;
        }
        order.completeTask("T-1");
        complete(order);
        return order;
    }

    public static final Instant COMPLETED_AT = Instant.parse("2026-12-02T10:00:00Z");

    public static void complete(RepairOrder order) {
        order.completeOrder(new BigDecimal("390.00"), COMPLETED_AT);
    }

    public static List<PricingRule> productRules() {
        return List.of(new UrgentSurchargeRule(), new CorporateDiscountRule(), new MinimumPriceRule());
    }

    public static void assertAmount(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), () -> "expected " + expected + " but was " + actual);
    }
}
