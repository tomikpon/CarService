package carservice.domain.model;

import carservice.Fixtures;
import carservice.domain.enums.OrderStatus;
import carservice.domain.enums.Specialization;
import carservice.domain.exception.DomainException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static carservice.Fixtures.mechanic;
import static carservice.Fixtures.orderIn;
import static carservice.Fixtures.task;
import static carservice.domain.enums.OrderStatus.APPROVED;
import static carservice.domain.enums.OrderStatus.CANCELLED;
import static carservice.domain.enums.OrderStatus.CREATED;
import static carservice.domain.enums.OrderStatus.DIAGNOSED;
import static carservice.domain.enums.OrderStatus.IN_PROGRESS;
import static carservice.domain.model.RepairOrderLifecycleTest.Action.ADD_TASK;
import static carservice.domain.model.RepairOrderLifecycleTest.Action.APPROVE;
import static carservice.domain.model.RepairOrderLifecycleTest.Action.ASSIGN_MECHANIC;
import static carservice.domain.model.RepairOrderLifecycleTest.Action.CANCEL;
import static carservice.domain.model.RepairOrderLifecycleTest.Action.COMPLETE_ORDER;
import static carservice.domain.model.RepairOrderLifecycleTest.Action.COMPLETE_TASK;
import static carservice.domain.model.RepairOrderLifecycleTest.Action.DIAGNOSE;
import static carservice.domain.model.RepairOrderLifecycleTest.Action.START_PROGRESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RepairOrderLifecycleTest {

    enum Action {
        ADD_TASK(order -> order.addTask(task("T-9", Specialization.GENERAL))),
        DIAGNOSE(order -> order.diagnose("Worn brakes")),
        APPROVE(RepairOrder::approve),
        ASSIGN_MECHANIC(order -> order.assignMechanic(mechanic("M-2", Specialization.GENERAL))),
        START_PROGRESS(RepairOrder::startProgress),
        COMPLETE_TASK(order -> order.completeTask("T-1")),
        COMPLETE_ORDER(Fixtures::complete),
        CANCEL(order -> order.cancel("Client declined"));

        private final Consumer<RepairOrder> call;

        Action(Consumer<RepairOrder> call) {
            this.call = call;
        }

        void applyTo(RepairOrder order) {
            call.accept(order);
        }
    }

    private static final Set<String> ALLOWED = Set.of(
            "CREATED:ADD_TASK", "DIAGNOSED:ADD_TASK",
            "CREATED:DIAGNOSE",
            "DIAGNOSED:APPROVE",
            "CREATED:ASSIGN_MECHANIC", "DIAGNOSED:ASSIGN_MECHANIC", "APPROVED:ASSIGN_MECHANIC",
            "APPROVED:START_PROGRESS",
            "IN_PROGRESS:COMPLETE_TASK",
            "IN_PROGRESS:COMPLETE_ORDER",
            "CREATED:CANCEL", "DIAGNOSED:CANCEL", "APPROVED:CANCEL");

    static Stream<Arguments> allowedTransitions() {
        return Stream.of(
                Arguments.of(CREATED, ADD_TASK, CREATED),
                Arguments.of(DIAGNOSED, ADD_TASK, DIAGNOSED),
                Arguments.of(CREATED, DIAGNOSE, DIAGNOSED),
                Arguments.of(DIAGNOSED, APPROVE, APPROVED),
                Arguments.of(CREATED, ASSIGN_MECHANIC, CREATED),
                Arguments.of(DIAGNOSED, ASSIGN_MECHANIC, DIAGNOSED),
                Arguments.of(APPROVED, ASSIGN_MECHANIC, APPROVED),
                Arguments.of(APPROVED, START_PROGRESS, IN_PROGRESS),
                Arguments.of(IN_PROGRESS, COMPLETE_TASK, IN_PROGRESS),
                Arguments.of(CREATED, CANCEL, CANCELLED),
                Arguments.of(DIAGNOSED, CANCEL, CANCELLED),
                Arguments.of(APPROVED, CANCEL, CANCELLED));
    }

    static Stream<Arguments> forbiddenTransitions() {
        return Arrays.stream(OrderStatus.values())
                .flatMap(status -> Arrays.stream(Action.values())
                        .filter(action -> !ALLOWED.contains(status + ":" + action))
                        .map(action -> Arguments.of(status, action)));
    }

    @ParameterizedTest(name = "{1} in {0} leads to {2}")
    @MethodSource("allowedTransitions")
    @DisplayName("Given an order in a status that permits the action When the action runs Then the order moves to the expected status and records one event")
    void allowedActionSucceeds(OrderStatus from, Action action, OrderStatus expected) {
        RepairOrder order = orderIn(from);
        int eventsBefore = order.getHistory().size();

        action.applyTo(order);

        assertEquals(expected, order.getStatus());
        assertEquals(eventsBefore + 1, order.getHistory().size());
    }

    @ParameterizedTest(name = "{1} in {0} is rejected")
    @MethodSource("forbiddenTransitions")
    @DisplayName("Given an order in a status that forbids the action When the action runs Then a domain error is raised and the order is unchanged")
    void forbiddenActionIsRejected(OrderStatus from, Action action) {
        RepairOrder order = orderIn(from);
        int eventsBefore = order.getHistory().size();

        assertThrows(DomainException.class, () -> action.applyTo(order));

        assertEquals(from, order.getStatus());
        assertEquals(eventsBefore, order.getHistory().size());
    }
}
