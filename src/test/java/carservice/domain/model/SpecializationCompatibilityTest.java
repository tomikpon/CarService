package carservice.domain.model;

import carservice.domain.enums.Specialization;
import carservice.domain.exception.DomainException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static carservice.Fixtures.mechanic;
import static carservice.Fixtures.order;
import static carservice.Fixtures.task;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SpecializationCompatibilityTest {

    @ParameterizedTest
    @CsvSource({
            "GENERAL, ENGINE",
            "ENGINE, BRAKES",
            "BRAKES, SUSPENSION",
            "SUSPENSION, DIAGNOSTICS",
            "DIAGNOSTICS, GENERAL"
    })
    @DisplayName("Given an order with a mechanic of one specialization When a task needing another specialization is added Then a domain error is raised and the task is not added")
    void addTaskRejectsIncompatibleTask(Specialization mechanicSpecialization, Specialization taskSpecialization) {
        RepairOrder order = order();
        order.assignMechanic(mechanic("M-1", mechanicSpecialization));

        DomainException error = assertThrows(DomainException.class, () -> order.addTask(task("T-1", taskSpecialization)));

        assertEquals("The assigned mechanic is not compatible with task T-1.", error.getMessage());
        assertEquals(0, order.getTasks().size());
    }

    @ParameterizedTest
    @EnumSource(Specialization.class)
    @DisplayName("Given an order with a mechanic When a task of the same specialization is added Then the task is accepted")
    void addTaskAcceptsMatchingTask(Specialization specialization) {
        RepairOrder order = order();
        order.assignMechanic(mechanic("M-1", specialization));

        order.addTask(task("T-1", specialization));

        assertEquals(1, order.getTasks().size());
    }

    @Test
    @DisplayName("Given an order without a mechanic When tasks of different specializations are added Then all of them are accepted")
    void addTaskWithoutMechanicAcceptsAnySpecialization() {
        RepairOrder order = order();

        order.addTask(task("T-1", Specialization.ENGINE));
        order.addTask(task("T-2", Specialization.BRAKES));

        assertEquals(2, order.getTasks().size());
    }

    @ParameterizedTest
    @CsvSource({
            "ENGINE, GENERAL",
            "BRAKES, ENGINE",
            "SUSPENSION, BRAKES",
            "DIAGNOSTICS, SUSPENSION",
            "GENERAL, DIAGNOSTICS"
    })
    @DisplayName("Given an order with a task of one specialization When a mechanic of another specialization is assigned Then a domain error is raised and the mechanic stays free")
    void assignRejectsIncompatibleMechanic(Specialization taskSpecialization, Specialization mechanicSpecialization) {
        RepairOrder order = order();
        order.addTask(task("T-1", taskSpecialization));
        Mechanic mechanic = mechanic("M-1", mechanicSpecialization);

        DomainException error = assertThrows(DomainException.class, () -> order.assignMechanic(mechanic));

        assertEquals("The mechanic is not compatible with all work in the order.", error.getMessage());
        assertNull(order.getMechanic());
        assertFalse(mechanic.isBusy());
    }

    @Test
    @DisplayName("Given an order with tasks of two specializations When a mechanic matching only one is assigned Then a domain error is raised")
    void assignRejectsMechanicMatchingOnlySomeTasks() {
        RepairOrder order = order();
        order.addTask(task("T-1", Specialization.GENERAL));
        order.addTask(task("T-2", Specialization.BRAKES));

        assertThrows(DomainException.class, () -> order.assignMechanic(mechanic("M-1", Specialization.GENERAL)));

        assertNull(order.getMechanic());
    }

    @Test
    @DisplayName("Given an order When a null mechanic is assigned Then a domain error is raised")
    void assignRejectsNullMechanic() {
        RepairOrder order = order();

        DomainException error = assertThrows(DomainException.class, () -> order.assignMechanic(null));

        assertEquals("Mechanic must not be null", error.getMessage());
    }
}
