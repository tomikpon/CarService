package carservice.service;

import carservice.domain.Car;
import carservice.domain.Client;
import carservice.domain.Mechanic;
import carservice.domain.RepairOrder;
import carservice.domain.ServiceTask;
import carservice.domain.enumerate.OrderPriority;
import carservice.domain.enumerate.OrderStatus;
import carservice.domain.enumerate.Specialization;
import carservice.exception.DomainException;
import carservice.exception.EntityAlreadyExistsException;
import carservice.exception.EntityNotFoundException;
import carservice.exception.InvalidArgumentException;
import carservice.pricing.PricingRuleEngine;
import carservice.repository.CarRepository;
import carservice.repository.MechanicRepository;
import carservice.repository.RepairOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static carservice.Fixtures.assertAmount;
import static carservice.Fixtures.car;
import static carservice.Fixtures.client;
import static carservice.Fixtures.corporateClient;
import static carservice.Fixtures.mechanic;
import static carservice.Fixtures.order;
import static carservice.Fixtures.orderIn;
import static carservice.Fixtures.productRules;
import static carservice.Fixtures.standardOrder;
import static carservice.Fixtures.task;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RepairOrderServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-02T10:15:30Z");

    @Mock
    private RepairOrderRepository orderRepository;

    @Mock
    private CarRepository carRepository;

    @Mock
    private MechanicRepository mechanicRepository;

    private RepairOrderService service;

    @BeforeEach
    void setUp() {
        service = newService(new PricingRuleEngine(productRules()));
    }

    private RepairOrderService newService(PricingRuleEngine engine) {
        return new RepairOrderService(orderRepository, carRepository, mechanicRepository, engine,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private void stored(RepairOrder order) {
        when(orderRepository.findById(order.getId())).thenReturn(Optional.of(order));
    }

    private static RepairOrder inProgressWithTasksDone(OrderPriority priority, Client owner) {
        RepairOrder order = standardOrder(priority, owner);
        order.diagnose("Routine service");
        order.approve();
        order.assignMechanic(mechanic("M-1", Specialization.GENERAL));
        order.startProgress();
        order.completeTask("T-1");
        order.completeTask("T-2");
        return order;
    }

    @Test
    @DisplayName("Given a registered car and a free order id When an order is created Then a CREATED order for that car is saved")
    void createOrderSavesNewOrder() {
        Car car = car("VIN-1", client());
        when(carRepository.findById("VIN-1")).thenReturn(Optional.of(car));
        when(orderRepository.save(any(RepairOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RepairOrder created = service.createOrder("O-1", "VIN-1", OrderPriority.URGENT);

        assertEquals(OrderStatus.CREATED, created.getStatus());
        assertEquals(OrderPriority.URGENT, created.getPriority());
        assertSame(car, created.getCar());
        verify(orderRepository).save(created);
    }

    @Test
    @DisplayName("Given an unknown VIN When an order is created Then a domain error is raised and no order is stored")
    void createOrderRejectsUnknownCar() {
        when(carRepository.findById("VIN-404")).thenReturn(Optional.empty());

        DomainException error = assertThrows(DomainException.class,
                () -> service.createOrder("O-1", "VIN-404", OrderPriority.NORMAL));

        assertEquals("Car with VIN VIN-404 not found", error.getMessage());
        verifyNoInteractions(orderRepository);
    }

    @Test
    @DisplayName("Given an existing order id When an order with that id is created Then a domain error is raised and nothing is saved")
    void createOrderRejectsDuplicateId() {
        when(carRepository.findById("VIN-1")).thenReturn(Optional.of(car("VIN-1", client())));
        when(orderRepository.existsById("O-1")).thenReturn(true);

        DomainException error = assertThrows(EntityAlreadyExistsException.class,
                () -> service.createOrder("O-1", "VIN-1", OrderPriority.NORMAL));

        assertEquals("Order O-1 already exists", error.getMessage());
        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("Given no stored order When it is requested Then a domain error says the order is not found")
    void getOrderRejectsMissingId() {
        when(orderRepository.findById("O-404")).thenReturn(Optional.empty());

        DomainException error = assertThrows(EntityNotFoundException.class, () -> service.getOrder("O-404"));

        assertEquals("Order O-404 not found", error.getMessage());
    }

    @Test
    @DisplayName("Given a CREATED order When a batch of tasks is added Then all tasks are added and the order is saved once")
    void addTasksSavesWholeBatchOnce() {
        RepairOrder order = order();
        stored(order);

        service.addTasks("O-1", List.of(task("T-1", "150.00", "40.00"), task("T-2", "100.00", "100.00")));

        assertEquals(List.of("T-1", "T-2"), order.getTasks().stream().map(ServiceTask::getId).toList());
        verify(orderRepository, times(1)).save(order);
    }

    @Test
    @DisplayName("Given a batch with an invalid task When it is added Then a domain error is raised and nothing is saved")
    void addTasksWithInvalidTaskSavesNothing() {
        stored(order());

        DomainException error = assertThrows(DomainException.class, () -> service.addTasks("O-1",
                List.of(task("T-1", "150.00", "40.00"), task("T-1", "1.00", "1.00"))));

        assertEquals("Task T-1 is already in order O-1", error.getMessage());
        verify(orderRepository, never()).save(any());
    }

    @ParameterizedTest(name = "batch = {0}")
    @NullAndEmptySource
    @DisplayName("Given a null or empty batch When it is added Then a domain error is raised and the repository is not touched")
    void addTasksRejectsEmptyBatch(List<ServiceTask> tasks) {
        DomainException error = assertThrows(DomainException.class, () -> service.addTasks("O-1", tasks));

        assertEquals("Task batch for order O-1 must not be empty", error.getMessage());
        verifyNoInteractions(orderRepository);
    }

    @Test
    @DisplayName("Given a CREATED order When one task is added Then the task is added and the order is saved")
    void addTaskSavesOrder() {
        RepairOrder order = order();
        stored(order);

        service.addTask("O-1", task("T-1", Specialization.GENERAL));

        assertEquals(1, order.getTasks().size());
        verify(orderRepository).save(order);
    }

    @Test
    @DisplayName("Given a task id used by another order When the task is added Then a domain error is raised and nothing is saved")
    void addTaskRejectsIdOfAnotherOrder() {
        RepairOrder order = order();
        stored(order);
        when(orderRepository.findTaskIdsInOtherOrders("O-1", List.of("T-1"))).thenReturn(List.of("T-1"));

        DomainException error = assertThrows(EntityAlreadyExistsException.class,
                () -> service.addTask("O-1", task("T-1", Specialization.GENERAL)));

        assertEquals("Task T-1 already belongs to another order", error.getMessage());
        assertTrue(order.getTasks().isEmpty());
        verify(orderRepository, never()).save(any());
    }

    static Stream<Arguments> transitions() {
        return Stream.of(
                Arguments.of(OrderStatus.CREATED, (Consumer<RepairOrderService>) s -> s.diagnose("O-1", "Brake wear"), OrderStatus.DIAGNOSED),
                Arguments.of(OrderStatus.DIAGNOSED, (Consumer<RepairOrderService>) s -> s.approve("O-1"), OrderStatus.APPROVED),
                Arguments.of(OrderStatus.APPROVED, (Consumer<RepairOrderService>) s -> s.startProgress("O-1"), OrderStatus.IN_PROGRESS),
                Arguments.of(OrderStatus.APPROVED, (Consumer<RepairOrderService>) s -> s.cancel("O-1", "Client declined"), OrderStatus.CANCELLED));
    }

    @ParameterizedTest(name = "{0} -> {2}")
    @MethodSource("transitions")
    @DisplayName("Given an order in a valid status When the service moves it Then the new status is saved")
    void transitionsAreSaved(OrderStatus from, Consumer<RepairOrderService> action, OrderStatus expected) {
        RepairOrder order = orderIn(from);
        stored(order);

        action.accept(service);

        assertEquals(expected, order.getStatus());
        verify(orderRepository).save(order);
    }

    @Test
    @DisplayName("Given an in-progress order When a task is completed through the service Then the task is completed and saved")
    void completeTaskSavesOrder() {
        RepairOrder order = orderIn(OrderStatus.IN_PROGRESS);
        stored(order);

        service.completeTask("O-1", "T-1");

        assertTrue(order.getTasks().get(0).isCompleted());
        verify(orderRepository).save(order);
    }

    @Test
    @DisplayName("Given a free mechanic When it is assigned through the service Then the mechanic is reserved and the order is saved")
    void assignMechanicReservesAndSaves() {
        RepairOrder order = order();
        Mechanic ivan = mechanic("M-1", Specialization.GENERAL);
        stored(order);
        when(mechanicRepository.findById("M-1")).thenReturn(Optional.of(ivan));

        service.assignMechanic("O-1", "M-1");

        assertSame(ivan, order.getMechanic());
        assertTrue(ivan.isBusy());
        verify(orderRepository).save(order);
    }

    @Test
    @DisplayName("Given an unknown mechanic id When it is assigned Then a domain error is raised and the order is not loaded")
    void assignMechanicRejectsUnknownMechanic() {
        when(mechanicRepository.findById("M-9")).thenReturn(Optional.empty());

        DomainException error = assertThrows(EntityNotFoundException.class, () -> service.assignMechanic("O-1", "M-9"));

        assertEquals("Mechanic M-9 not found", error.getMessage());
        verifyNoInteractions(orderRepository);
    }

    static Stream<Arguments> completionPrices() {
        return Stream.of(
                Arguments.of(OrderPriority.NORMAL, client(), "390.00"),
                Arguments.of(OrderPriority.URGENT, client(), "418.00"),
                Arguments.of(OrderPriority.NORMAL, corporateClient("20", "10"), "337.00"));
    }

    @ParameterizedTest(name = "{0} for {1} -> {2}")
    @MethodSource("completionPrices")
    @DisplayName("Given an in-progress order with all tasks done When it is completed Then the commercial price, status and time are saved together")
    void completeOrderStoresPriceStatusAndTime(OrderPriority priority, Client owner, String expectedPrice) {
        RepairOrder order = inProgressWithTasksDone(priority, owner);
        Mechanic mechanic = order.getMechanic();
        stored(order);
        when(orderRepository.save(order)).thenReturn(order);

        RepairOrder completed = service.completeOrder("O-1");

        assertEquals(OrderStatus.COMPLETED, completed.getStatus());
        assertAmount(expectedPrice, completed.getFinalPrice());
        assertEquals(NOW, completed.getCompletedAt());
        assertFalse(mechanic.isBusy());
        verify(orderRepository).save(order);
    }

    @Test
    @DisplayName("Given an in-progress order with a pending task When it is completed Then a domain error is raised, no price is calculated and nothing is saved")
    void completeOrderWithPendingTaskSavesNothing() {
        PricingRuleEngine engine = mock(PricingRuleEngine.class);
        service = newService(engine);
        RepairOrder order = orderIn(OrderStatus.IN_PROGRESS);
        stored(order);

        DomainException error = assertThrows(DomainException.class, () -> service.completeOrder("O-1"));

        assertEquals("Cannot complete order O-1: some tasks are not completed", error.getMessage());
        verifyNoInteractions(engine);
        verify(orderRepository, never()).save(any());
        assertEquals(OrderStatus.IN_PROGRESS, order.getStatus());
    }

    @Test
    @DisplayName("Given an order that is not in progress When it is completed Then a domain error is raised and nothing is saved")
    void completeOrderRejectsWrongStatus() {
        stored(orderIn(OrderStatus.APPROVED));

        DomainException error = assertThrows(DomainException.class, () -> service.completeOrder("O-1"));

        assertEquals("Only in-progress orders can be completed.", error.getMessage());
        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("Given a failing pricing engine When an order is completed Then the order stays in progress and nothing is saved")
    void completeOrderWithPricingFailureSavesNothing() {
        PricingRuleEngine engine = mock(PricingRuleEngine.class);
        service = newService(engine);
        RepairOrder order = inProgressWithTasksDone(OrderPriority.NORMAL, client());
        stored(order);
        when(engine.calculate(order)).thenThrow(new DomainException("Pricing failed"));

        assertThrows(DomainException.class, () -> service.completeOrder("O-1"));

        assertEquals(OrderStatus.IN_PROGRESS, order.getStatus());
        assertNull(order.getFinalPrice());
        assertTrue(order.getMechanic().isBusy());
        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("Given a stored order When its price is calculated Then the rule engine result is returned without saving")
    void calculatePriceDoesNotSave() {
        stored(standardOrder(OrderPriority.URGENT, client()));

        assertAmount("418.00", service.calculatePrice("O-1").total());
        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("Given orders in the database When they are searched by VIN Then the repository query is used")
    void searchByVinDelegatesToRepository() {
        List<RepairOrder> orders = List.of(order());
        when(orderRepository.findByVin("VIN-O-1")).thenReturn(orders);

        assertSame(orders, service.findOrdersByVin("VIN-O-1"));
    }

    @Test
    @DisplayName("Given no status When orders are listed Then all orders are returned")
    void findOrdersWithoutStatusReturnsAll() {
        List<RepairOrder> orders = List.of(order());
        when(orderRepository.findAll()).thenReturn(orders);

        assertSame(orders, service.findOrders(null));
    }

    @Test
    @DisplayName("Given a status When orders are listed Then only orders in that status are requested")
    void findOrdersFiltersByStatus() {
        List<RepairOrder> orders = List.of(order());
        when(orderRepository.findByStatus(OrderStatus.CREATED)).thenReturn(orders);

        assertSame(orders, service.findOrders(OrderStatus.CREATED));
    }

    @Test
    @DisplayName("Given a mechanic id When active orders are searched Then completed and cancelled orders are excluded")
    @SuppressWarnings("unchecked")
    void mechanicSearchExcludesClosedStatuses() {
        ArgumentCaptor<List<OrderStatus>> excluded = ArgumentCaptor.forClass(List.class);
        when(orderRepository.findByMechanicIdExcludingStatuses(any(), excluded.capture())).thenReturn(List.of());

        service.findOrdersByMechanicId("M-1");

        assertEquals(List.of(OrderStatus.COMPLETED, OrderStatus.CANCELLED), excluded.getValue());
    }

    @ParameterizedTest(name = "id = \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    @DisplayName("Given a blank order id When the order is requested Then an invalid argument error is raised and the repository is not touched")
    void blankOrderIdIsRejected(String orderId) {
        InvalidArgumentException error = assertThrows(InvalidArgumentException.class, () -> service.getOrder(orderId));

        assertEquals("A service identifier must not be blank", error.getMessage());
        verifyNoInteractions(orderRepository);
    }
}
