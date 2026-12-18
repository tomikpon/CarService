package carservice.app;

import carservice.domain.enums.OrderPriority;
import carservice.domain.enums.OrderStatus;
import carservice.domain.enums.Specialization;
import carservice.domain.exception.DomainException;
import carservice.domain.model.RepairOrder;
import carservice.domain.model.ServiceTask;
import carservice.service.RegistrationService;
import carservice.service.RepairOrderService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
@Profile("!test")
public class CarServiceDemoRunner implements CommandLineRunner {

    private static final String CLIENT_ID = "C-1";
    private static final String CLIENT_NAME = "Anna Koval";
    private static final String CLIENT_PHONE = "+380501112233";
    private static final String CORPORATE_CLIENT_ID = "C-2";
    private static final String CORPORATE_CLIENT_NAME = "Oleh Bondar";
    private static final String CORPORATE_CLIENT_PHONE = "+380502223344";
    private static final String COMPANY_NAME = "FleetCo";
    private static final BigDecimal CORPORATE_LABOR_DISCOUNT = new BigDecimal("20");
    private static final BigDecimal CORPORATE_PARTS_DISCOUNT = new BigDecimal("10");
    private static final String VIN = "DEMO-VIN-001";
    private static final String CAR_BRAND = "Volkswagen";
    private static final String CAR_MODEL = "Golf";
    private static final int CAR_YEAR = 2018;
    private static final String CORPORATE_VIN = "CORP-VIN-001";
    private static final String CORPORATE_CAR_BRAND = "Toyota";
    private static final String CORPORATE_CAR_MODEL = "Corolla";
    private static final int CORPORATE_CAR_YEAR = 2022;
    private static final String DUPLICATE_CAR_BRAND = "Skoda";
    private static final String DUPLICATE_CAR_MODEL = "Octavia";
    private static final int DUPLICATE_CAR_YEAR = 2020;
    private static final String MECHANIC_ID = "M-1";
    private static final String MECHANIC_NAME = "Ivan";

    private static final String DEMO_ORDER = "O-1";
    private static final String BATCH_ORDER = "O-2";
    private static final String URGENT_ORDER = "O-4";
    private static final String CORPORATE_ORDER = "O-8";
    private static final String MISSING_ORDER = "O-404";
    private static final String DIAGNOSIS_NOTES = "Worn brakes, oil due";

    private static final String FIRST_TASK_SUFFIX = "-T1";
    private static final String SECOND_TASK_SUFFIX = "-T2";
    private static final String EXTRA_TASK_SUFFIX = "-T9";
    private static final String BRAKE_PADS = "Brake pads";
    private static final String BRAKE_PADS_AGAIN = "Brake pads again";
    private static final String OIL_CHANGE = "Oil change";
    private static final String EXTRA_TASK = "Extra";
    private static final BigDecimal BRAKE_PADS_PARTS = new BigDecimal("150.00");
    private static final BigDecimal BRAKE_PADS_LABOR = new BigDecimal("40.00");
    private static final BigDecimal OIL_CHANGE_PARTS = new BigDecimal("100.00");
    private static final BigDecimal OIL_CHANGE_LABOR = new BigDecimal("100.00");

    private static final String ORDER_CREATED_FORMAT = "Order %s created -> %s";
    private static final String RESTART_FORMAT = "Run the application again to load and complete order %s.";
    private static final String ORDER_LOADED_FORMAT = "Order %s loaded from database -> %s";
    private static final String ORDER_COMPLETED_FORMAT = "Order %s completed -> final price: %s, completed at: %s";
    private static final String COMPLETED_SUMMARY_FORMAT = "status: %s, final price: %s, completed at: %s";
    private static final String ACTIVE_SUMMARY_FORMAT = "status: %s, tasks: %d, mechanic: %s";
    private static final String BASE_PRICE_FORMAT = "Base price (NORMAL): parts %s, labor %s, total %s";
    private static final String URGENT_PRICE_FORMAT = "Commercial price (URGENT): %s";
    private static final String CORPORATE_PRICE_FORMAT = "Corporate price (NORMAL): %s";
    private static final String TASKS_AFTER_ROLLBACK_FORMAT = "Tasks in %s after rollback: %d";
    private static final String EXPECTED_ERROR_FORMAT = "%s: expected error - %s";
    private static final String MISSING_ERROR_FORMAT = "[FAIL] %s: no error raised";

    private static final String MODIFY_COMPLETED_LABEL = "Modifying a completed order";
    private static final String DUPLICATE_VIN_LABEL = "Duplicate VIN registration";
    private static final String INVALID_BATCH_LABEL = "Batch with an invalid task";
    private static final String INVALID_COMPLETION_LABEL = "Completing an order that is not in progress";
    private static final String MISSING_ORDER_LABEL = "Getting a missing order";

    private final RegistrationService registrationService;
    private final RepairOrderService orderService;

    public CarServiceDemoRunner(RegistrationService registrationService, RepairOrderService orderService) {
        this.registrationService = registrationService;
        this.orderService = orderService;
    }

    @Override
    public void run(String... args) {
        ensureReferenceData();
        orderService.findOrder(DEMO_ORDER).ifPresentOrElse(this::continueDemoOrder, this::createDemoOrder);
        printPrices();
        runNegativeScenarios();
    }

    private void ensureReferenceData() {
        if (registrationService.findClient(CLIENT_ID).isEmpty()) {
            registrationService.registerClient(CLIENT_ID, CLIENT_NAME, CLIENT_PHONE);
        }
        if (registrationService.findCar(VIN).isEmpty()) {
            registrationService.registerCar(VIN, CAR_BRAND, CAR_MODEL, CAR_YEAR, CLIENT_ID);
        }
        if (registrationService.findMechanic(MECHANIC_ID).isEmpty()) {
            registrationService.registerMechanic(MECHANIC_ID, MECHANIC_NAME, Specialization.GENERAL);
        }
        if (registrationService.findClient(CORPORATE_CLIENT_ID).isEmpty()) {
            registrationService.registerCorporateClient(CORPORATE_CLIENT_ID, CORPORATE_CLIENT_NAME, CORPORATE_CLIENT_PHONE,
                    COMPANY_NAME, CORPORATE_LABOR_DISCOUNT, CORPORATE_PARTS_DISCOUNT);
        }
        if (registrationService.findCar(CORPORATE_VIN).isEmpty()) {
            registrationService.registerCar(CORPORATE_VIN, CORPORATE_CAR_BRAND, CORPORATE_CAR_MODEL, CORPORATE_CAR_YEAR,
                    CORPORATE_CLIENT_ID);
        }
    }

    private void createDemoOrder() {
        orderService.createOrder(DEMO_ORDER, VIN, OrderPriority.NORMAL);
        orderService.addTasks(DEMO_ORDER, standardTasks(DEMO_ORDER));
        orderService.diagnose(DEMO_ORDER, DIAGNOSIS_NOTES);
        orderService.approve(DEMO_ORDER);
        orderService.assignMechanic(DEMO_ORDER, MECHANIC_ID);
        orderService.startProgress(DEMO_ORDER);
        System.out.println(String.format(ORDER_CREATED_FORMAT, DEMO_ORDER, activeSummary(orderService.getOrder(DEMO_ORDER))));
        System.out.println(String.format(RESTART_FORMAT, DEMO_ORDER));
    }

    private void continueDemoOrder(RepairOrder order) {
        if (order.getStatus() == OrderStatus.IN_PROGRESS) {
            System.out.println(String.format(ORDER_LOADED_FORMAT, DEMO_ORDER, activeSummary(order)));
            order.getTasks().stream()
                    .filter(task -> !task.isCompleted())
                    .map(ServiceTask::getId)
                    .forEach(taskId -> orderService.completeTask(DEMO_ORDER, taskId));
            RepairOrder completed = orderService.completeOrder(DEMO_ORDER);
            System.out.println(String.format(ORDER_COMPLETED_FORMAT, DEMO_ORDER, completed.getFinalPrice(),
                    completed.getCompletedAt()));
            return;
        }
        System.out.println(String.format(ORDER_LOADED_FORMAT, DEMO_ORDER, String.format(COMPLETED_SUMMARY_FORMAT,
                order.getStatus(), order.getFinalPrice(), order.getCompletedAt())));
        expectError(MODIFY_COMPLETED_LABEL, () -> orderService.addTask(DEMO_ORDER, new ServiceTask(
                DEMO_ORDER + EXTRA_TASK_SUFFIX, EXTRA_TASK, BigDecimal.ONE, BigDecimal.ONE, Specialization.GENERAL)));
    }

    private void printPrices() {
        RepairOrder demo = orderService.getOrder(DEMO_ORDER);
        System.out.println(String.format(BASE_PRICE_FORMAT, demo.getBaseParts(), demo.getBaseLabor(),
                demo.getBaseParts().add(demo.getBaseLabor())));
        ensureQuoteOrder(URGENT_ORDER, VIN, OrderPriority.URGENT);
        System.out.println(String.format(URGENT_PRICE_FORMAT, orderService.calculatePrice(URGENT_ORDER).total()));
        ensureQuoteOrder(CORPORATE_ORDER, CORPORATE_VIN, OrderPriority.NORMAL);
        System.out.println(String.format(CORPORATE_PRICE_FORMAT, orderService.calculatePrice(CORPORATE_ORDER).total()));
    }

    private void ensureQuoteOrder(String orderId, String vin, OrderPriority priority) {
        if (orderService.findOrder(orderId).isEmpty()) {
            orderService.createOrder(orderId, vin, priority);
            orderService.addTasks(orderId, standardTasks(orderId));
        }
    }

    private void runNegativeScenarios() {
        expectError(DUPLICATE_VIN_LABEL, () -> registrationService.registerCar(VIN, DUPLICATE_CAR_BRAND,
                DUPLICATE_CAR_MODEL, DUPLICATE_CAR_YEAR, CLIENT_ID));
        if (orderService.findOrder(BATCH_ORDER).isEmpty()) {
            orderService.createOrder(BATCH_ORDER, VIN, OrderPriority.NORMAL);
        }
        String taskId = BATCH_ORDER + FIRST_TASK_SUFFIX;
        ServiceTask valid = new ServiceTask(taskId, BRAKE_PADS, BRAKE_PADS_PARTS, BRAKE_PADS_LABOR, Specialization.GENERAL);
        ServiceTask duplicate = new ServiceTask(taskId, BRAKE_PADS_AGAIN, BigDecimal.ONE, BigDecimal.ONE, Specialization.GENERAL);
        expectError(INVALID_BATCH_LABEL, () -> orderService.addTasks(BATCH_ORDER, List.of(valid, duplicate)));
        System.out.println(String.format(TASKS_AFTER_ROLLBACK_FORMAT, BATCH_ORDER,
                orderService.getOrder(BATCH_ORDER).getTasks().size()));
        expectError(INVALID_COMPLETION_LABEL, () -> orderService.completeOrder(BATCH_ORDER));
        expectError(MISSING_ORDER_LABEL, () -> orderService.getOrder(MISSING_ORDER));
    }

    private static List<ServiceTask> standardTasks(String orderId) {
        return List.of(
                new ServiceTask(orderId + FIRST_TASK_SUFFIX, BRAKE_PADS, BRAKE_PADS_PARTS, BRAKE_PADS_LABOR, Specialization.GENERAL),
                new ServiceTask(orderId + SECOND_TASK_SUFFIX, OIL_CHANGE, OIL_CHANGE_PARTS, OIL_CHANGE_LABOR, Specialization.GENERAL));
    }

    private static String activeSummary(RepairOrder order) {
        return String.format(ACTIVE_SUMMARY_FORMAT, order.getStatus(), order.getTasks().size(),
                order.getMechanic().getFullName());
    }

    private static void expectError(String label, Runnable action) {
        try {
            action.run();
            System.out.println(String.format(MISSING_ERROR_FORMAT, label));
        } catch (DomainException e) {
            System.out.println(String.format(EXPECTED_ERROR_FORMAT, label, e.getMessage()));
        }
    }
}
