package carservice;

import carservice.domain.enums.OrderPriority;
import carservice.domain.enums.Specialization;
import carservice.domain.exception.DomainException;
import carservice.domain.model.Car;
import carservice.domain.model.Client;
import carservice.domain.model.Mechanic;
import carservice.domain.model.ServiceOrder;
import carservice.domain.model.ServiceTask;
import carservice.service.CarService;

import java.math.BigDecimal;

public class CarServiceDemo {

    private static final String VIN = "DEMO-VIN-001";

    public static void main(String[] args) {
        CarService service = new CarService();
        Client client = service.registerClient("C-1", "Anna Koval", "+380501112233");
        Car car = service.registerCar(VIN, "Volkswagen", "Golf", 2018, client);
        Mechanic ivan = service.registerMechanic("M-1", "Ivan", Specialization.GENERAL);
        Mechanic petro = service.registerMechanic("M-2", "Petro", Specialization.DIAGNOSTICS);

        ServiceOrder order = service.createOrder("O-1", VIN, OrderPriority.NORMAL);
        addStandardTasks(order);
        order.diagnose("Worn brakes, oil due");
        order.approve();
        order.assignMechanic(ivan);
        order.startProgress();
        order.completeTask("T-1");
        order.completeTask("T-2");
        order.completeOrder();
        System.out.println("Positive order flow completed.");
        System.out.println("Total order cost: " + order.calculateTotalCost());

        ServiceOrder urgent = service.createOrder("O-4", VIN, OrderPriority.URGENT);
        addStandardTasks(urgent);
        System.out.println("Normal order total cost: " + order.calculateTotalCost());
        System.out.println("Urgent order total cost: " + urgent.calculateTotalCost());

        expectError("Duplicate VIN registration", " - ",
                () -> service.registerCar(VIN, "Skoda", "Octavia", 2020, client));

        ServiceOrder empty = service.createOrder("O-5", VIN, OrderPriority.NORMAL);
        empty.diagnose("Nothing found");
        expectError("Approving an empty order", " - ", empty::approve);

        expectError("Assigning an incompatible mechanic", " - ", () -> urgent.assignMechanic(petro));

        urgent.diagnose("Same work, urgent");
        urgent.approve();
        expectError("Starting an order without a mechanic", " - ", urgent::startProgress);

        ServiceOrder active = service.createOrder("O-6", VIN, OrderPriority.NORMAL);
        addStandardTasks(active);
        active.diagnose("Routine service");
        active.approve();
        active.assignMechanic(ivan);
        active.startProgress();
        ServiceOrder second = service.createOrder("O-7", VIN, OrderPriority.NORMAL);
        expectError("Assigning a busy mechanic", " - ", () -> second.assignMechanic(ivan));

        expectError("Modifying a completed order", " - ",
                () -> order.addTask(new ServiceTask("T-9", "Extra", BigDecimal.ONE, BigDecimal.ONE, Specialization.GENERAL)));

        expectError("Invalid status transition check", " -> ", empty::completeOrder);

        // Parts 250.00 -10% = 225.00; labor 140.00 -20% = 112.00; total 337.00
        Client fleet = service.registerCorporateClient("C-2", "Oleh Bondar", "+380502223344", "FleetCo",
                new BigDecimal("20"), new BigDecimal("10"));
        service.registerCar("CORP-VIN-001", "Toyota", "Corolla", 2022, fleet);
        ServiceOrder corporate = service.createOrder("O-8", "CORP-VIN-001", OrderPriority.NORMAL);
        addStandardTasks(corporate);
        System.out.println("Corporate order total cost: " + corporate.calculateTotalCost());
        if (corporate.calculateTotalCost().compareTo(new BigDecimal("337.00")) != 0) {
            System.out.println("[FAIL] Corporate discount: expected 337.00");
        }

        expectError("Corporate discount over 100%", " - ",
                () -> service.registerCorporateClient("C-3", "X", "+380500000000", "BadCo",
                        new BigDecimal("101"), BigDecimal.ZERO));
    }

    private static void addStandardTasks(ServiceOrder o) {
        o.addTask(new ServiceTask("T-1", "Brake pads", new BigDecimal("150.00"), new BigDecimal("40.00"), Specialization.GENERAL));
        o.addTask(new ServiceTask("T-2", "Oil change", new BigDecimal("100.00"), new BigDecimal("100.00"), Specialization.GENERAL));
    }

    private static void expectError(String label, String separator, Runnable action) {
        try {
            action.run();
            System.out.println("[FAIL] " + label + ": no error raised");
        } catch (DomainException e) {
            System.out.println(label + ": expected error" + separator + e.getMessage());
        }
    }
}
