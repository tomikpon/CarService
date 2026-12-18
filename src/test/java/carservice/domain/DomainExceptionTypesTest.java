package carservice.domain;

import carservice.domain.enumerate.OrderStatus;
import carservice.domain.enumerate.Specialization;
import carservice.exception.DomainException;
import carservice.exception.EntityAlreadyExistsException;
import carservice.exception.EntityNotFoundException;
import carservice.exception.InvalidArgumentException;
import carservice.exception.InvalidStateTransitionException;
import carservice.exception.MechanicAlreadyAssignedException;
import carservice.exception.MechanicNotCompatibleException;
import carservice.exception.OrderModificationNotAllowedException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static carservice.Fixtures.mechanic;
import static carservice.Fixtures.order;
import static carservice.Fixtures.orderIn;
import static carservice.Fixtures.task;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DomainExceptionTypesTest {

    static Stream<Arguments> violations() {
        return Stream.of(
                Arguments.of("blank client id", InvalidArgumentException.class,
                        (Executable) () -> new Client(" ", "Anna Koval", "+380501112233")),
                Arguments.of("approving an empty order", InvalidStateTransitionException.class,
                        (Executable) () -> {
                            RepairOrder order = order();
                            order.diagnose("Nothing found");
                            order.approve();
                        }),
                Arguments.of("modifying a completed order", OrderModificationNotAllowedException.class,
                        (Executable) () -> orderIn(OrderStatus.COMPLETED).addTask(task("T-9", Specialization.GENERAL))),
                Arguments.of("assigning an incompatible mechanic", MechanicNotCompatibleException.class,
                        (Executable) () -> orderIn(OrderStatus.CREATED).assignMechanic(mechanic("M-2", Specialization.DIAGNOSTICS))),
                Arguments.of("assigning a busy mechanic", MechanicAlreadyAssignedException.class,
                        (Executable) () -> {
                            Mechanic ivan = mechanic("M-1", Specialization.GENERAL);
                            order().assignMechanic(ivan);
                            order().assignMechanic(ivan);
                        }),
                Arguments.of("completing a task of another order", EntityNotFoundException.class,
                        (Executable) () -> orderIn(OrderStatus.IN_PROGRESS).completeTask("T-404")),
                Arguments.of("adding the same task twice", EntityAlreadyExistsException.class,
                        (Executable) () -> {
                            RepairOrder order = order();
                            order.addTask(task("T-1", Specialization.GENERAL));
                            order.addTask(task("T-1", Specialization.GENERAL));
                        }));
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("violations")
    @DisplayName("Given a broken business rule When the operation runs Then a specific DomainException subclass is thrown")
    void eachRuleThrowsItsOwnType(String scenario, Class<? extends DomainException> expected, Executable action) {
        DomainException error = assertThrows(expected, action);

        assertInstanceOf(DomainException.class, error);
    }
}
