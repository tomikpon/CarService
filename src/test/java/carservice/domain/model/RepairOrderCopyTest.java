package carservice.domain.model;

import carservice.domain.enums.OrderPriority;
import carservice.domain.enums.OrderStatus;
import carservice.domain.enums.Specialization;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static carservice.Fixtures.order;
import static carservice.Fixtures.orderIn;
import static carservice.Fixtures.task;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RepairOrderCopyTest {

    @Test
    @DisplayName("Given an approved order with a mechanic and a task When it is copied Then the copy is a new object with the same id, car, priority, status, mechanic, tasks and history")
    void copyKeepsState() {
        RepairOrder original = orderIn(OrderStatus.APPROVED);

        RepairOrder copy = original.copy();

        assertNotSame(original, copy);
        assertEquals("O-1", copy.getId());
        assertSame(original.getCar(), copy.getCar());
        assertEquals(OrderPriority.NORMAL, copy.getPriority());
        assertEquals(OrderStatus.APPROVED, copy.getStatus());
        assertSame(original.getMechanic(), copy.getMechanic());
        assertEquals(List.of("T-1"), copy.getTasks().stream().map(ServiceTask::getId).toList());
        assertEquals(List.of("CREATED", "TASK_ADDED", "MECHANIC_ASSIGNED", "DIAGNOSED", "APPROVED"),
                copy.getHistory().stream().map(OrderEvent::getType).toList());
    }

    @Test
    @DisplayName("Given a copy of a created order When a task is added to the copy Then the original keeps only its own task")
    void addingTaskToCopyKeepsOriginalTasks() {
        RepairOrder original = orderIn(OrderStatus.CREATED);
        RepairOrder copy = original.copy();

        copy.addTask(task("T-2", Specialization.GENERAL));

        assertEquals(1, original.getTasks().size());
        assertEquals(2, copy.getTasks().size());
    }

    @Test
    @DisplayName("Given a copy of an in-progress order When a task is completed in the copy Then the original task stays pending")
    void completingTaskInCopyKeepsOriginalTaskPending() {
        RepairOrder original = orderIn(OrderStatus.IN_PROGRESS);
        RepairOrder copy = original.copy();

        copy.completeTask("T-1");

        assertFalse(original.getTasks().get(0).isCompleted());
        assertTrue(copy.getTasks().get(0).isCompleted());
    }

    @Test
    @DisplayName("Given an in-progress order whose task is completed When it is copied Then the copied task is a separate object that is still completed")
    void copyKeepsTaskStatus() {
        RepairOrder original = orderIn(OrderStatus.IN_PROGRESS);
        original.completeTask("T-1");

        RepairOrder copy = original.copy();

        assertNotSame(original.getTasks().get(0), copy.getTasks().get(0));
        assertTrue(copy.getTasks().get(0).isCompleted());
    }

    @Test
    @DisplayName("Given a copy of a created order When the copy is diagnosed Then the original keeps its status and history")
    void domainCallOnCopyKeepsOriginal() {
        RepairOrder original = order();
        RepairOrder copy = original.copy();

        copy.diagnose("Brake wear");

        assertEquals(OrderStatus.CREATED, original.getStatus());
        assertEquals(1, original.getHistory().size());
    }
}
