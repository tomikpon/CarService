package carservice.domain.model;

import carservice.domain.enums.OrderPriority;
import carservice.domain.enums.OrderStatus;
import carservice.domain.enums.Specialization;
import carservice.domain.exception.DomainException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static carservice.Fixtures.client;
import static carservice.Fixtures.complete;
import static carservice.Fixtures.mechanic;
import static carservice.Fixtures.order;
import static carservice.Fixtures.task;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MechanicReservationTest {

    @Test
    @DisplayName("Given a free mechanic When it is assigned to an order Then it becomes busy and is the order's mechanic")
    void assignmentReservesMechanic() {
        RepairOrder order = orderWithTask("O-1");
        Mechanic ivan = mechanic("M-1", Specialization.GENERAL);

        order.assignMechanic(ivan);

        assertTrue(ivan.isBusy());
        assertSame(ivan, order.getMechanic());
    }

    @Test
    @DisplayName("Given a mechanic reserved by one order When another order assigns it Then a domain error is raised and the second order has no mechanic")
    void reservedMechanicCannotBeAssignedElsewhere() {
        Mechanic ivan = mechanic("M-1", Specialization.GENERAL);
        orderWithTask("O-1").assignMechanic(ivan);
        RepairOrder second = orderWithTask("O-2");

        DomainException error = assertThrows(DomainException.class, () -> second.assignMechanic(ivan));

        assertEquals("The mechanic is already assigned to an order.", error.getMessage());
        assertNull(second.getMechanic());
    }

    @Test
    @DisplayName("Given an order with a mechanic When it is reassigned to another mechanic Then the previous one is released and the new one is reserved")
    void reassignmentReleasesPreviousMechanic() {
        RepairOrder order = orderWithTask("O-1");
        Mechanic ivan = mechanic("M-1", Specialization.GENERAL);
        Mechanic petro = mechanic("M-2", Specialization.GENERAL);
        order.assignMechanic(ivan);

        order.assignMechanic(petro);

        assertFalse(ivan.isBusy());
        assertTrue(petro.isBusy());
        assertSame(petro, order.getMechanic());
    }

    @Test
    @DisplayName("Given an order with a mechanic When reassignment fails on an incompatible mechanic Then the previous mechanic stays assigned and reserved")
    void failedIncompatibleReassignmentKeepsPreviousMechanic() {
        RepairOrder order = orderWithTask("O-1");
        Mechanic ivan = mechanic("M-1", Specialization.GENERAL);
        Mechanic petro = mechanic("M-2", Specialization.DIAGNOSTICS);
        order.assignMechanic(ivan);

        assertThrows(DomainException.class, () -> order.assignMechanic(petro));

        assertTrue(ivan.isBusy());
        assertFalse(petro.isBusy());
        assertSame(ivan, order.getMechanic());
    }

    @Test
    @DisplayName("Given an order with a mechanic When reassignment fails on a busy mechanic Then the previous mechanic stays assigned and reserved")
    void failedBusyReassignmentKeepsPreviousMechanic() {
        Mechanic ivan = mechanic("M-1", Specialization.GENERAL);
        Mechanic petro = mechanic("M-2", Specialization.GENERAL);
        RepairOrder order = orderWithTask("O-1");
        order.assignMechanic(ivan);
        orderWithTask("O-2").assignMechanic(petro);

        assertThrows(DomainException.class, () -> order.assignMechanic(petro));

        assertTrue(ivan.isBusy());
        assertSame(ivan, order.getMechanic());
    }

    @Test
    @DisplayName("Given an order with a mechanic When the same mechanic is assigned again Then a domain error is raised and the mechanic stays reserved")
    void assigningSameMechanicAgainIsRejected() {
        RepairOrder order = orderWithTask("O-1");
        Mechanic ivan = mechanic("M-1", Specialization.GENERAL);
        order.assignMechanic(ivan);

        assertThrows(DomainException.class, () -> order.assignMechanic(ivan));

        assertTrue(ivan.isBusy());
        assertSame(ivan, order.getMechanic());
    }

    @Test
    @DisplayName("Given an approved order with a reserved mechanic When work starts Then the order is IN_PROGRESS and the mechanic stays busy")
    void startProgressKeepsReservation() {
        RepairOrder order = orderWithTask("O-1");
        Mechanic ivan = mechanic("M-1", Specialization.GENERAL);
        order.assignMechanic(ivan);
        order.diagnose("Brake wear");
        order.approve();

        order.startProgress();

        assertEquals(OrderStatus.IN_PROGRESS, order.getStatus());
        assertTrue(ivan.isBusy());
    }

    @Test
    @DisplayName("Given an in-progress order with all tasks done When it is completed Then the mechanic is released")
    void completionReleasesMechanic() {
        Mechanic ivan = mechanic("M-1", Specialization.GENERAL);
        RepairOrder order = inProgressOrder(ivan);
        order.completeTask("T-1");

        complete(order);

        assertFalse(ivan.isBusy());
    }

    @Test
    @DisplayName("Given an in-progress order with a pending task When completion fails Then the mechanic stays busy")
    void failedCompletionKeepsMechanicBusy() {
        Mechanic ivan = mechanic("M-1", Specialization.GENERAL);
        RepairOrder order = inProgressOrder(ivan);

        assertThrows(DomainException.class, () -> complete(order));

        assertTrue(ivan.isBusy());
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"CREATED", "DIAGNOSED", "APPROVED"})
    @DisplayName("Given an order with a reserved mechanic in a cancellable status When it is cancelled Then the mechanic is released")
    void cancellationReleasesMechanic(OrderStatus status) {
        Mechanic ivan = mechanic("M-1", Specialization.GENERAL);
        RepairOrder order = orderWithTask("O-1");
        order.assignMechanic(ivan);
        moveTo(order, status);

        order.cancel("Client declined");

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        assertFalse(ivan.isBusy());
    }

    @Test
    @DisplayName("Given an order without a mechanic When it is cancelled Then it is CANCELLED without a release error")
    void cancellationWithoutMechanicSucceeds() {
        RepairOrder order = orderWithTask("O-1");

        order.cancel("Client declined");

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        assertNull(order.getMechanic());
    }

    private static void moveTo(RepairOrder order, OrderStatus status) {
        if (status == OrderStatus.CREATED) {
            return;
        }
        order.diagnose("Brake wear");
        if (status == OrderStatus.APPROVED) {
            order.approve();
        }
    }

    private static RepairOrder orderWithTask(String id) {
        RepairOrder order = order(id, OrderPriority.NORMAL, client());
        order.addTask(task("T-1", Specialization.GENERAL));
        return order;
    }

    private static RepairOrder inProgressOrder(Mechanic mechanic) {
        RepairOrder order = orderWithTask("O-1");
        order.assignMechanic(mechanic);
        order.diagnose("Brake wear");
        order.approve();
        order.startProgress();
        return order;
    }
}
