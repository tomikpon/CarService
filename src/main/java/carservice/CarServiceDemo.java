package carservice;

import carservice.domain.enums.OrderPriority;
import carservice.domain.enums.Specialization;
import carservice.domain.exception.DomainException;
import carservice.domain.model.Client;
import carservice.domain.model.RepairOrder;
import carservice.domain.model.ServiceTask;
import carservice.domain.pricing.CorporateDiscountRule;
import carservice.domain.pricing.MinimumPriceRule;
import carservice.domain.pricing.PricingRule;
import carservice.domain.pricing.PricingRuleEngine;
import carservice.domain.pricing.UrgentSurchargeRule;
import carservice.repository.InMemoryRepairOrderRepository;
import carservice.repository.RepairOrderRepository;
import carservice.service.CarService;

import java.math.BigDecimal;
import java.util.List;

public class CarServiceDemo {

    private static final String VIN = "DEMO-VIN-001";
    private static final String CORPORATE_VIN = "CORP-VIN-001";

    public static void main(String[] args) {
        RepairOrderRepository repository = new InMemoryRepairOrderRepository();
        List<PricingRule> rules = List.of(new UrgentSurchargeRule(), new CorporateDiscountRule(), new MinimumPriceRule());
        PricingRuleEngine pricingEngine = new PricingRuleEngine(rules);
        CarService service = new CarService(repository, pricingEngine);

        Client client = service.registerClient("C-1", "Anna Koval", "+380501112233");
        service.registerCar(VIN, "Volkswagen", "Golf", 2018, client);
        service.registerMechanic("M-1", "Ivan", Specialization.GENERAL);
        service.registerMechanic("M-2", "Petro", Specialization.DIAGNOSTICS);

        service.createOrder("O-1", VIN, OrderPriority.NORMAL);
        addStandardTasks(service, "O-1");
        service.diagnose("O-1", "Worn brakes, oil due");
        service.approve("O-1");
        service.assignMechanic("O-1", "M-1");
        service.startProgress("O-1");
        service.completeTask("O-1", "T-1");
        service.completeTask("O-1", "T-2");
        service.completeOrder("O-1");
        System.out.println("Positive order flow completed.");

        RepairOrder completed = service.getOrder("O-1");
        BigDecimal baseParts = completed.getBaseParts();
        BigDecimal baseLabor = completed.getBaseLabor();
        System.out.println("Base price (NORMAL): parts " + baseParts + ", labor " + baseLabor
                + ", total " + baseParts.add(baseLabor));
        System.out.println("Commercial price (NORMAL): " + service.calculatePrice("O-1").total());

        service.createOrder("O-4", VIN, OrderPriority.URGENT);
        addStandardTasks(service, "O-4");
        System.out.println("Commercial price (URGENT): " + service.calculatePrice("O-4").total());

        Client fleet = service.registerCorporateClient("C-2", "Oleh Bondar", "+380502223344", "FleetCo",
                new BigDecimal("20"), new BigDecimal("10"));
        service.registerCar(CORPORATE_VIN, "Toyota", "Corolla", 2022, fleet);
        service.createOrder("O-8", CORPORATE_VIN, OrderPriority.NORMAL);
        addStandardTasks(service, "O-8");
        System.out.println("Corporate price (NORMAL): " + service.calculatePrice("O-8").total());

        expectError("Duplicate VIN registration",
                () -> service.registerCar(VIN, "Skoda", "Octavia", 2020, client));

        service.createOrder("O-5", VIN, OrderPriority.NORMAL);
        service.diagnose("O-5", "Nothing found");
        expectError("Approving an empty order", () -> service.approve("O-5"));

        expectError("Assigning an incompatible mechanic", () -> service.assignMechanic("O-4", "M-2"));

        service.diagnose("O-4", "Same work, urgent");
        service.approve("O-4");
        expectError("Starting an order without a mechanic", () -> service.startProgress("O-4"));

        service.createOrder("O-6", VIN, OrderPriority.NORMAL);
        addStandardTasks(service, "O-6");
        service.diagnose("O-6", "Routine service");
        service.approve("O-6");
        service.assignMechanic("O-6", "M-1");
        service.startProgress("O-6");
        service.createOrder("O-7", VIN, OrderPriority.NORMAL);
        expectError("Assigning a busy mechanic", () -> service.assignMechanic("O-7", "M-1"));

        expectError("Modifying a completed order", () -> service.addTask("O-1",
                new ServiceTask("T-9", "Extra", BigDecimal.ONE, BigDecimal.ONE, Specialization.GENERAL)));

        expectError("Invalid status transition", () -> service.completeOrder("O-5"));

        expectError("Getting a missing order through the service", () -> service.getOrder("O-404"));

        expectError("Corporate discount over 100%",
                () -> service.registerCorporateClient("C-3", "X", "+380500000000", "BadCo",
                        new BigDecimal("101"), BigDecimal.ZERO));
    }

    private static void addStandardTasks(CarService service, String orderId) {
        service.addTask(orderId, new ServiceTask("T-1", "Brake pads", new BigDecimal("150.00"), new BigDecimal("40.00"), Specialization.GENERAL));
        service.addTask(orderId, new ServiceTask("T-2", "Oil change", new BigDecimal("100.00"), new BigDecimal("100.00"), Specialization.GENERAL));
    }

    private static void expectError(String label, Runnable action) {
        try {
            action.run();
            System.out.println("[FAIL] " + label + ": no error raised");
        } catch (DomainException e) {
            System.out.println(label + ": expected error - " + e.getMessage());
        }
    }
}
