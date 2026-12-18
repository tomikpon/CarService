package carservice.integration;

import carservice.domain.enums.OrderPriority;
import carservice.domain.enums.OrderStatus;
import carservice.domain.enums.Specialization;
import carservice.domain.exception.DomainException;
import carservice.domain.model.OrderEvent;
import carservice.domain.model.RepairOrder;
import carservice.domain.model.ServiceTask;
import carservice.domain.pricing.PricingRuleEngine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

class RepairOrderIT extends IntegrationTest {

    @MockitoSpyBean
    private PricingRuleEngine pricingEngine;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        registerReferenceData();
    }

    private void completeAllTasks(String orderId) {
        orderService.getOrder(orderId).getTasks().stream()
                .map(ServiceTask::getId)
                .forEach(taskId -> orderService.completeTask(orderId, taskId));
    }

    @Test
    @DisplayName("Given Flyway migrations When the context starts Then all three schema versions are applied")
    void flywayAppliesAllMigrations() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success ORDER BY installed_rank", String.class);

        assertEquals(List.of("1", "2", "3"), versions);
    }

    @Test
    @DisplayName("Given a full lifecycle When the order is reloaded in a new transaction Then tasks, history, price, time and status come from the database")
    void fullLifecycleIsPersisted() {
        createInProgressOrder("O-1", VIN, OrderPriority.NORMAL);
        completeAllTasks("O-1");

        orderService.completeOrder("O-1");
        RepairOrder reloaded = orderService.getOrder("O-1");

        assertEquals(OrderStatus.COMPLETED, reloaded.getStatus());
        assertEquals(new BigDecimal("390.00"), reloaded.getFinalPrice());
        assertEquals(IntegrationTestConfiguration.FIXED_NOW, reloaded.getCompletedAt());
        assertEquals(List.of("O-1-T1", "O-1-T2"), reloaded.getTasks().stream().map(ServiceTask::getId).toList());
        assertTrue(reloaded.getTasks().stream().allMatch(ServiceTask::isCompleted));
        assertEquals("COMPLETED", reloaded.getHistory().getLast().getType());
        assertEquals("Anna Koval", reloaded.getCar().getOwner().getFullName());
        assertFalse(registrationService.findMechanic("M-1").orElseThrow().isBusy());
    }

    @ParameterizedTest(name = "{0} order for car {1} -> {2}")
    @CsvSource({"NORMAL, IT-VIN-001, 390.00", "URGENT, IT-VIN-001, 418.00", "NORMAL, IT-CORP-001, 337.00"})
    @DisplayName("Given a priority and an owner When the order is completed Then the commercial price is stored")
    void completionStoresCommercialPrice(OrderPriority priority, String vin, String expectedPrice) {
        createInProgressOrder("O-1", vin, priority);
        completeAllTasks("O-1");

        orderService.completeOrder("O-1");

        assertEquals(new BigDecimal(expectedPrice), orderService.getOrder("O-1").getFinalPrice());
    }

    @Test
    @DisplayName("Given a batch with an invalid task When it is added Then no task from the batch is stored")
    void invalidBatchIsRolledBack() {
        orderService.createOrder("O-1", VIN, OrderPriority.NORMAL);
        ServiceTask valid = new ServiceTask("O-1-T1", "Brake pads", new BigDecimal("150.00"), new BigDecimal("40.00"), Specialization.GENERAL);
        ServiceTask duplicate = new ServiceTask("O-1-T1", "Again", BigDecimal.ONE, BigDecimal.ONE, Specialization.GENERAL);

        assertThrows(DomainException.class, () -> orderService.addTasks("O-1", List.of(valid, duplicate)));

        RepairOrder reloaded = orderService.getOrder("O-1");
        assertTrue(reloaded.getTasks().isEmpty());
        assertEquals(List.of("CREATED"), reloaded.getHistory().stream().map(OrderEvent::getType).toList());
        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM service_tasks", Integer.class));
    }

    @Test
    @DisplayName("Given a pending task When the order is completed Then nothing changes in the database")
    void completionWithPendingTaskIsRolledBack() {
        createInProgressOrder("O-1", VIN, OrderPriority.NORMAL);
        orderService.completeTask("O-1", "O-1-T1");

        assertThrows(DomainException.class, () -> orderService.completeOrder("O-1"));

        RepairOrder reloaded = orderService.getOrder("O-1");
        assertEquals(OrderStatus.IN_PROGRESS, reloaded.getStatus());
        assertNull(reloaded.getFinalPrice());
        assertNull(reloaded.getCompletedAt());
        assertTrue(registrationService.findMechanic("M-1").orElseThrow().isBusy());
    }

    @Test
    @DisplayName("Given a pricing failure When the order is completed Then status, price, time and mechanic are not changed")
    void completionWithPricingFailureIsRolledBack() {
        createInProgressOrder("O-1", VIN, OrderPriority.NORMAL);
        completeAllTasks("O-1");
        doThrow(new DomainException("Forced pricing failure")).when(pricingEngine).calculate(any(RepairOrder.class));

        assertThrows(DomainException.class, () -> orderService.completeOrder("O-1"));

        RepairOrder reloaded = orderService.getOrder("O-1");
        assertEquals(OrderStatus.IN_PROGRESS, reloaded.getStatus());
        assertNull(reloaded.getFinalPrice());
        assertTrue(registrationService.findMechanic("M-1").orElseThrow().isBusy());
    }

    @Test
    @DisplayName("Given a registered VIN When it is registered again Then the original car stays unchanged")
    void duplicateVinIsRejected() {
        assertThrows(DomainException.class,
                () -> registrationService.registerCar(VIN, "Skoda", "Octavia", 2020, "C-1"));

        assertEquals("Volkswagen", registrationService.findCar(VIN).orElseThrow().getBrand());
        assertEquals(2, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM cars", Integer.class));
    }

    @Test
    @DisplayName("Given a corporate owner When the car is loaded outside a transaction Then the owner keeps its corporate discounts")
    void corporateOwnerIsLoadedWithSubclass() {
        assertEquals(new BigDecimal("20.00"),
                registrationService.findCar(CORPORATE_VIN).orElseThrow().getOwner().getLaborDiscountPercent());
    }

    @Test
    @DisplayName("Given stored orders When they are searched by status, VIN and mechanic Then relations are usable outside a transaction")
    void searchesLoadRelations() {
        createInProgressOrder("O-1", VIN, OrderPriority.NORMAL);
        orderService.createOrder("O-2", CORPORATE_VIN, OrderPriority.NORMAL);

        List<RepairOrder> inProgress = orderService.findOrdersByStatus(OrderStatus.IN_PROGRESS);
        List<RepairOrder> byVin = orderService.findOrdersByVin(CORPORATE_VIN);
        List<RepairOrder> byMechanic = orderService.findOrdersByMechanicId("M-1");

        assertEquals("Anna Koval", inProgress.getFirst().getCar().getOwner().getFullName());
        assertEquals(2, inProgress.getFirst().getTasks().size());
        assertEquals(List.of("O-2"), byVin.stream().map(RepairOrder::getId).toList());
        assertEquals("Ivan", byMechanic.getFirst().getMechanic().getFullName());
    }

    @Test
    @DisplayName("Given a completed order When active orders of its mechanic are searched Then the order is not returned")
    void mechanicSearchSkipsCompletedOrders() {
        createInProgressOrder("O-1", VIN, OrderPriority.NORMAL);
        completeAllTasks("O-1");

        orderService.completeOrder("O-1");

        assertTrue(orderService.findOrdersByMechanicId("M-1").isEmpty());
    }
}
