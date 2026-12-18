package carservice.repository;

import carservice.domain.enums.OrderPriority;
import carservice.domain.enums.OrderStatus;
import carservice.domain.enums.Specialization;
import carservice.domain.exception.DomainException;
import carservice.domain.model.Car;
import carservice.domain.model.RepairOrder;
import carservice.domain.model.ServiceTask;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

import static carservice.Fixtures.car;
import static carservice.Fixtures.client;
import static carservice.Fixtures.mechanic;
import static carservice.Fixtures.order;
import static carservice.Fixtures.orderIn;
import static carservice.Fixtures.task;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryRepairOrderRepositoryTest {

    @Test
    @DisplayName("Given a saved order When it is found by id Then a separate copy with the same id, status and tasks is returned")
    void savedOrderIsFoundById() {
        InMemoryRepairOrderRepository repository = new InMemoryRepairOrderRepository();
        RepairOrder order = orderWithMechanic("O-1", "M-1");
        repository.save(order);

        RepairOrder found = repository.findById("O-1").orElseThrow();

        assertNotSame(order, found);
        assertEquals("O-1", found.getId());
        assertEquals(OrderStatus.CREATED, found.getStatus());
        assertEquals(List.of("T-1"), found.getTasks().stream().map(ServiceTask::getId).toList());
    }

    @Test
    @DisplayName("Given a saved order When the caller changes its own object after saving Then the stored order is unchanged")
    void saveStoresCopy() {
        InMemoryRepairOrderRepository repository = new InMemoryRepairOrderRepository();
        RepairOrder order = order();
        repository.save(order);

        order.diagnose("Brake wear");

        assertEquals(OrderStatus.CREATED, repository.findById("O-1").orElseThrow().getStatus());
    }

    @Test
    @DisplayName("Given a loaded order When a domain method runs on it without save Then the repository still returns the stored state")
    void unsavedChangeIsNotVisible() {
        InMemoryRepairOrderRepository repository = new InMemoryRepairOrderRepository();
        repository.save(order());
        RepairOrder loaded = repository.findById("O-1").orElseThrow();

        loaded.diagnose("Brake wear");

        RepairOrder stored = repository.findById("O-1").orElseThrow();
        assertEquals(OrderStatus.CREATED, stored.getStatus());
        assertEquals(1, stored.getHistory().size());
    }

    @Test
    @DisplayName("Given a loaded order changed by a domain method When it is saved Then findById returns the updated state")
    void savedChangeIsVisible() {
        InMemoryRepairOrderRepository repository = new InMemoryRepairOrderRepository();
        repository.save(order());
        RepairOrder loaded = repository.findById("O-1").orElseThrow();
        loaded.diagnose("Brake wear");

        repository.save(loaded);

        RepairOrder stored = repository.findById("O-1").orElseThrow();
        assertEquals(OrderStatus.DIAGNOSED, stored.getStatus());
        assertEquals("DIAGNOSED", stored.getHistory().get(stored.getHistory().size() - 1).getType());
    }

    @Test
    @DisplayName("Given an empty repository When a missing id is looked up Then the result is empty")
    void missingIdIsEmpty() {
        InMemoryRepairOrderRepository repository = new InMemoryRepairOrderRepository();

        Optional<RepairOrder> found = repository.findById("O-404");

        assertTrue(found.isEmpty());
    }

    @Test
    @DisplayName("Given a saved order When existence is checked Then its id exists and another id does not")
    void existsByIdReflectsSavedOrders() {
        InMemoryRepairOrderRepository repository = new InMemoryRepairOrderRepository();
        repository.save(order());

        boolean saved = repository.existsById("O-1");
        boolean other = repository.existsById("O-2");

        assertTrue(saved);
        assertFalse(other);
    }

    @Test
    @DisplayName("Given a saved order When another order with the same id is saved Then it replaces the first one")
    void saveIsUpsertById() {
        InMemoryRepairOrderRepository repository = new InMemoryRepairOrderRepository();
        repository.save(order("O-1", OrderPriority.NORMAL, client()));
        RepairOrder replacement = order("O-1", OrderPriority.URGENT, client());

        repository.save(replacement);

        assertEquals(1, repository.findAll().size());
        assertEquals(OrderPriority.URGENT, repository.findById("O-1").orElseThrow().getPriority());
    }

    @Test
    @DisplayName("Given orders O-2, O-1, O-3 When all are listed Then every order is returned once")
    void findAllReturnsEveryOrder() {
        InMemoryRepairOrderRepository repository = new InMemoryRepairOrderRepository();
        repository.save(order("O-2", OrderPriority.NORMAL, client()));
        repository.save(order("O-1", OrderPriority.NORMAL, client()));
        repository.save(order("O-3", OrderPriority.NORMAL, client()));

        List<String> ids = ids(repository.findAll());

        assertEquals(3, ids.size());
        assertEquals(Set.of("O-1", "O-2", "O-3"), Set.copyOf(ids));
    }

    @Test
    @DisplayName("Given orders O-1 and O-2 When O-1 is saved again Then it is not duplicated")
    void upsertDoesNotDuplicate() {
        InMemoryRepairOrderRepository repository = new InMemoryRepairOrderRepository();
        RepairOrder first = order("O-1", OrderPriority.NORMAL, client());
        repository.save(first);
        repository.save(order("O-2", OrderPriority.NORMAL, client()));

        repository.save(first);

        List<String> ids = ids(repository.findAll());
        assertEquals(2, ids.size());
        assertEquals(Set.of("O-1", "O-2"), Set.copyOf(ids));
    }

    @Test
    @DisplayName("Given a list returned by findAll When another order is saved Then the earlier list does not change")
    void findAllReturnsCopy() {
        InMemoryRepairOrderRepository repository = new InMemoryRepairOrderRepository();
        repository.save(order("O-1", OrderPriority.NORMAL, client()));
        List<RepairOrder> before = repository.findAll();

        repository.save(order("O-2", OrderPriority.NORMAL, client()));

        assertEquals(List.of("O-1"), ids(before));
    }

    @Test
    @DisplayName("Given a repository When a null order is saved Then a domain error is raised and nothing is stored")
    void saveRejectsNull() {
        InMemoryRepairOrderRepository repository = new InMemoryRepairOrderRepository();

        DomainException error = assertThrows(DomainException.class, () -> repository.save(null));

        assertEquals("Order to save must not be null", error.getMessage());
        assertTrue(repository.findAll().isEmpty());
    }

    @ParameterizedTest
    @CsvSource({
            "CREATED, O-1",
            "DIAGNOSED, O-2",
            "CANCELLED, O-3",
            "COMPLETED, ''"
    })
    @DisplayName("Given orders in different statuses When they are searched by status Then only orders in that status are returned")
    void findByStatusFilters(OrderStatus status, String expectedIds) {
        InMemoryRepairOrderRepository repository = new InMemoryRepairOrderRepository();
        RepairOrder created = order("O-1", OrderPriority.NORMAL, client());
        RepairOrder diagnosed = order("O-2", OrderPriority.NORMAL, client());
        diagnosed.diagnose("Brake wear");
        RepairOrder cancelled = order("O-3", OrderPriority.NORMAL, client());
        cancelled.cancel("Client declined");
        repository.save(created);
        repository.save(diagnosed);
        repository.save(cancelled);

        List<RepairOrder> found = repository.findByStatus(status);

        assertEquals(expectedIds, String.join(",", ids(found)));
    }

    @Test
    @DisplayName("Given two orders for one car and one for another When they are searched by VIN Then only that car's orders are returned in order")
    void findByVinFilters() {
        InMemoryRepairOrderRepository repository = new InMemoryRepairOrderRepository();
        Car golf = car("VIN-GOLF", client());
        repository.save(new RepairOrder("O-1", golf, OrderPriority.NORMAL));
        repository.save(order("O-2", OrderPriority.NORMAL, client()));
        repository.save(new RepairOrder("O-3", golf, OrderPriority.URGENT));

        List<RepairOrder> found = repository.findByVin("VIN-GOLF");

        assertEquals(List.of("O-1", "O-3"), ids(found));
    }

    @Test
    @DisplayName("Given stored orders When an unknown VIN is searched Then the result is empty")
    void findByUnknownVinIsEmpty() {
        InMemoryRepairOrderRepository repository = new InMemoryRepairOrderRepository();
        repository.save(order());

        List<RepairOrder> found = repository.findByVin("VIN-404");

        assertTrue(found.isEmpty());
    }

    @Test
    @DisplayName("Given orders with different mechanics and one without When they are searched by mechanic id Then only that mechanic's orders are returned")
    void findByMechanicIdFilters() {
        InMemoryRepairOrderRepository repository = new InMemoryRepairOrderRepository();
        repository.save(orderWithMechanic("O-1", "M-1"));
        repository.save(order("O-2", OrderPriority.NORMAL, client()));
        repository.save(orderWithMechanic("O-3", "M-2"));

        List<RepairOrder> found = repository.findByMechanicId("M-1");

        assertEquals(List.of("O-1"), ids(found));
    }

    @Test
    @DisplayName("Given approved, in-progress, completed, cancelled and unassigned orders When they are searched by mechanic M-1 Then only the approved and in-progress orders are returned")
    void findByMechanicIdReturnsActiveOrdersOnly() {
        InMemoryRepairOrderRepository repository = new InMemoryRepairOrderRepository();
        repository.save(orderIn("O-1", OrderStatus.APPROVED));
        repository.save(orderIn("O-2", OrderStatus.IN_PROGRESS));
        repository.save(orderIn("O-3", OrderStatus.COMPLETED));
        repository.save(orderIn("O-4", OrderStatus.CANCELLED));
        repository.save(order("O-5", OrderPriority.NORMAL, client()));

        List<RepairOrder> found = repository.findByMechanicId("M-1");

        assertEquals(List.of("O-1", "O-2"), ids(found));
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"COMPLETED", "CANCELLED"})
    @DisplayName("Given a closed order that had mechanic M-1 When it is found by id Then getMechanic still returns M-1 for history")
    void closedOrderKeepsMechanicReference(OrderStatus status) {
        InMemoryRepairOrderRepository repository = new InMemoryRepairOrderRepository();
        repository.save(orderIn("O-1", status));

        RepairOrder found = repository.findById("O-1").orElseThrow();

        assertEquals("M-1", found.getMechanic().getId());
    }

    static Stream<Arguments> searches() {
        return Stream.of(
                Arguments.of("findAll", (Function<InMemoryRepairOrderRepository, List<RepairOrder>>) r -> r.findAll()),
                Arguments.of("findByStatus", (Function<InMemoryRepairOrderRepository, List<RepairOrder>>) r -> r.findByStatus(OrderStatus.CREATED)),
                Arguments.of("findByVin", (Function<InMemoryRepairOrderRepository, List<RepairOrder>>) r -> r.findByVin("VIN-O-1")),
                Arguments.of("findByMechanicId", (Function<InMemoryRepairOrderRepository, List<RepairOrder>>) r -> r.findByMechanicId("M-1")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("searches")
    @DisplayName("Given a list returned by a search When it is modified Then the list rejects the change and the repository keeps its order")
    void searchResultsAreUnmodifiable(String name, Function<InMemoryRepairOrderRepository, List<RepairOrder>> search) {
        InMemoryRepairOrderRepository repository = new InMemoryRepairOrderRepository();
        repository.save(orderWithMechanic("O-1", "M-1"));
        List<RepairOrder> result = search.apply(repository);

        assertThrows(UnsupportedOperationException.class, result::clear);

        assertEquals(1, repository.findAll().size());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("searches")
    @DisplayName("Given an order returned by a search When a task is added to it without save Then the stored order keeps its tasks")
    void searchResultsAreCopies(String name, Function<InMemoryRepairOrderRepository, List<RepairOrder>> search) {
        InMemoryRepairOrderRepository repository = new InMemoryRepairOrderRepository();
        repository.save(orderWithMechanic("O-1", "M-1"));
        RepairOrder returned = search.apply(repository).get(0);

        returned.addTask(task("T-2", Specialization.GENERAL));

        assertEquals(1, repository.findById("O-1").orElseThrow().getTasks().size());
    }

    private static RepairOrder orderWithMechanic(String orderId, String mechanicId) {
        RepairOrder order = order(orderId, OrderPriority.NORMAL, client());
        order.addTask(task("T-1", Specialization.GENERAL));
        order.assignMechanic(mechanic(mechanicId, Specialization.GENERAL));
        return order;
    }

    private static List<String> ids(List<RepairOrder> orders) {
        return orders.stream().map(RepairOrder::getId).toList();
    }
}
