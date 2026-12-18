package carservice.domain.model;

import carservice.domain.enums.OrderPriority;
import carservice.domain.enums.OrderStatus;
import carservice.domain.enums.Specialization;
import carservice.domain.exception.DomainException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static carservice.Fixtures.car;
import static carservice.Fixtures.client;
import static carservice.Fixtures.complete;
import static carservice.Fixtures.mechanic;
import static carservice.Fixtures.order;
import static carservice.Fixtures.task;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RepairOrderRulesTest {

    @Test
    @DisplayName("Given a new order When it is created Then it starts in CREATED with one CREATED event")
    void newOrderStartsCreated() {
        Car car = car("VIN-1", client());

        RepairOrder order = new RepairOrder("O-1", car, OrderPriority.NORMAL);

        assertEquals(OrderStatus.CREATED, order.getStatus());
        assertEquals(1, order.getHistory().size());
        assertEquals("CREATED", order.getHistory().get(0).getType());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    @DisplayName("Given a blank order id When the order is created Then a domain error is raised")
    void blankOrderIdIsRejected(String id) {
        Car car = car("VIN-1", client());

        DomainException error = assertThrows(DomainException.class, () -> new RepairOrder(id, car, OrderPriority.NORMAL));

        assertEquals("Order id must not be blank", error.getMessage());
    }

    @Test
    @DisplayName("Given no car When the order is created Then a domain error is raised")
    void orderWithoutCarIsRejected() {
        String id = "O-1";

        DomainException error = assertThrows(DomainException.class, () -> new RepairOrder(id, null, OrderPriority.NORMAL));

        assertEquals("Order O-1 must have a car", error.getMessage());
    }

    @Test
    @DisplayName("Given no priority When the order is created Then a domain error is raised")
    void orderWithoutPriorityIsRejected() {
        Car car = car("VIN-1", client());

        DomainException error = assertThrows(DomainException.class, () -> new RepairOrder("O-1", car, null));

        assertEquals("Order O-1 must have a priority", error.getMessage());
    }

    @Test
    @DisplayName("Given an in-progress order with all tasks completed When it is completed Then it is COMPLETED and logs a COMPLETED event")
    void completeOrderWithAllTasksDone() {
        RepairOrder order = inProgressOrder();
        order.completeTask("T-1");

        complete(order);

        assertEquals(OrderStatus.COMPLETED, order.getStatus());
        assertEquals("COMPLETED", order.getHistory().get(order.getHistory().size() - 1).getType());
    }

    @Test
    @DisplayName("Given an in-progress order with a pending task When it is completed Then a domain error is raised and it stays IN_PROGRESS")
    void completeOrderWithPendingTaskIsRejected() {
        RepairOrder order = inProgressOrder();

        DomainException error = assertThrows(DomainException.class, () -> complete(order));

        assertEquals("Cannot complete order O-1: some tasks are not completed", error.getMessage());
        assertEquals(OrderStatus.IN_PROGRESS, order.getStatus());
    }

    @Test
    @DisplayName("Given an in-progress order When an unknown task is completed Then a domain error is raised and the real task stays pending")
    void completeUnknownTaskIsRejected() {
        RepairOrder order = inProgressOrder();

        DomainException error = assertThrows(DomainException.class, () -> order.completeTask("T-404"));

        assertEquals("Task T-404 does not belong to order O-1", error.getMessage());
        assertFalse(order.getTasks().get(0).isCompleted());
    }

    @Test
    @DisplayName("Given a completed task When it is completed again Then a domain error is raised")
    void completeTaskTwiceIsRejected() {
        RepairOrder order = inProgressOrder();
        order.completeTask("T-1");

        DomainException error = assertThrows(DomainException.class, () -> order.completeTask("T-1"));

        assertEquals("Task T-1 is already completed", error.getMessage());
    }

    @Test
    @DisplayName("Given a diagnosed order without tasks When it is approved Then a domain error is raised and it stays DIAGNOSED")
    void approveEmptyOrderIsRejected() {
        RepairOrder order = order();
        order.diagnose("Nothing found");

        DomainException error = assertThrows(DomainException.class, order::approve);

        assertEquals("An order cannot be approved without service work.", error.getMessage());
        assertEquals(OrderStatus.DIAGNOSED, order.getStatus());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    @DisplayName("Given blank diagnosis notes When the order is diagnosed Then a domain error is raised and it stays CREATED")
    void blankDiagnosisIsRejected(String notes) {
        RepairOrder order = order();

        assertThrows(DomainException.class, () -> order.diagnose(notes));

        assertEquals(OrderStatus.CREATED, order.getStatus());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    @DisplayName("Given a blank cancellation reason When the order is cancelled Then a domain error is raised and it stays CREATED")
    void blankCancelReasonIsRejected(String reason) {
        RepairOrder order = order();

        assertThrows(DomainException.class, () -> order.cancel(reason));

        assertEquals(OrderStatus.CREATED, order.getStatus());
    }

    @Test
    @DisplayName("Given an order When it is cancelled with a reason Then the reason is recorded as the CANCELLED event description")
    void cancelRecordsReason() {
        RepairOrder order = order();

        order.cancel("Client declined");

        OrderEvent last = order.getHistory().get(order.getHistory().size() - 1);
        assertEquals("CANCELLED", last.getType());
        assertEquals("Client declined", last.getDescription());
    }

    @Test
    @DisplayName("Given an order with task T-1 When another task with id T-1 is added Then a domain error is raised and only one task remains")
    void duplicateTaskIsRejected() {
        RepairOrder order = order();
        order.addTask(task("T-1", Specialization.GENERAL));

        assertThrows(DomainException.class, () -> order.addTask(task("T-1", Specialization.ENGINE)));

        assertEquals(1, order.getTasks().size());
    }

    @Test
    @DisplayName("Given an order When a null task is added Then a domain error is raised")
    void nullTaskIsRejected() {
        RepairOrder order = order();

        DomainException error = assertThrows(DomainException.class, () -> order.addTask(null));

        assertEquals("Task must not be null", error.getMessage());
    }

    @Test
    @DisplayName("Given an order When its task and history views are modified Then the views reject the change")
    void taskAndHistoryViewsAreReadOnly() {
        RepairOrder order = order();

        Executable addTask = () -> order.getTasks().add(task("T-1", Specialization.GENERAL));
        Executable clearHistory = () -> order.getHistory().clear();

        assertThrows(UnsupportedOperationException.class, addTask);
        assertThrows(UnsupportedOperationException.class, clearHistory);
    }

    private static RepairOrder inProgressOrder() {
        RepairOrder order = order();
        order.addTask(task("T-1", Specialization.GENERAL));
        order.diagnose("Brake wear");
        order.approve();
        order.assignMechanic(mechanic("M-1", Specialization.GENERAL));
        order.startProgress();
        return order;
    }
}
