package carservice.service;

import carservice.domain.enums.OrderPriority;
import carservice.domain.enums.OrderStatus;
import carservice.domain.enums.Specialization;
import carservice.domain.exception.DomainException;
import carservice.domain.model.Client;
import carservice.domain.model.Mechanic;
import carservice.domain.model.RepairOrder;
import carservice.domain.pricing.PriceResult;
import carservice.domain.pricing.PricingRuleEngine;
import carservice.repository.RepairOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static carservice.Fixtures.client;
import static carservice.Fixtures.order;
import static carservice.Fixtures.orderIn;
import static carservice.Fixtures.productRules;
import static carservice.Fixtures.standardOrder;
import static carservice.Fixtures.task;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CarServiceTest {

    interface ServiceCall {
        void run(CarService service);
    }

    @Mock
    private RepairOrderRepository repository;

    private CarService service;
    private Client anna;
    private Mechanic petro;

    @BeforeEach
    void setUp() {
        service = new CarService(repository, new PricingRuleEngine(productRules()));
        anna = service.registerClient("C-1", "Anna Koval", "+380501112233");
        service.registerCar("VIN-1", "Volkswagen", "Golf", 2018, anna);
        petro = service.registerMechanic("M-2", "Petro", Specialization.GENERAL);
        service.registerMechanic("M-3", "Oksana", Specialization.DIAGNOSTICS);
    }

    @Test
    @DisplayName("Given a registered car and a free order id When an order is created Then a CREATED order for that car is saved and the caller gets a separate copy")
    void createOrderSavesNewOrder() {
        when(repository.existsById("O-1")).thenReturn(false);
        ArgumentCaptor<RepairOrder> saved = ArgumentCaptor.forClass(RepairOrder.class);

        RepairOrder returned = service.createOrder("O-1", "VIN-1", OrderPriority.URGENT);

        verify(repository).save(saved.capture());
        assertEquals(OrderStatus.CREATED, saved.getValue().getStatus());
        assertEquals("VIN-1", saved.getValue().getCar().getVin());
        assertNotSame(saved.getValue(), returned);
        assertEquals("O-1", returned.getId());
    }

    @Test
    @DisplayName("Given an existing order id When an order with that id is created Then a domain error is raised and nothing is saved")
    void createOrderRejectsDuplicateId() {
        when(repository.existsById("O-1")).thenReturn(true);

        DomainException error = assertThrows(DomainException.class,
                () -> service.createOrder("O-1", "VIN-1", OrderPriority.NORMAL));

        assertEquals("Order O-1 already exists", error.getMessage());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Given an unknown VIN When an order is created Then a domain error is raised and the repository is not touched")
    void createOrderRejectsUnknownCar() {
        String vin = "VIN-404";

        DomainException error = assertThrows(DomainException.class,
                () -> service.createOrder("O-1", vin, OrderPriority.NORMAL));

        assertEquals("Car with VIN VIN-404 not found", error.getMessage());
        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("Given no stored order When it is requested through the service Then a domain error says the order is not found")
    void getOrderRejectsMissingId() {
        when(repository.findById("O-404")).thenReturn(Optional.empty());

        DomainException error = assertThrows(DomainException.class, () -> service.getOrder("O-404"));

        assertEquals("Order O-404 not found", error.getMessage());
    }

    static Stream<Arguments> successfulOperations() {
        return Stream.of(
                Arguments.of("addTask", fixture(OrderStatus.CREATED),
                        call(s -> s.addTask("O-1", task("T-9", Specialization.GENERAL))), "TASK_ADDED"),
                Arguments.of("diagnose", fixture(OrderStatus.CREATED),
                        call(s -> s.diagnose("O-1", "Brake wear")), "DIAGNOSED"),
                Arguments.of("approve", fixture(OrderStatus.DIAGNOSED),
                        call(s -> s.approve("O-1")), "APPROVED"),
                Arguments.of("assignMechanic", fixture(OrderStatus.APPROVED),
                        call(s -> s.assignMechanic("O-1", "M-2")), "MECHANIC_ASSIGNED"),
                Arguments.of("startProgress", fixture(OrderStatus.APPROVED),
                        call(s -> s.startProgress("O-1")), "IN_PROGRESS"),
                Arguments.of("completeTask", fixture(OrderStatus.IN_PROGRESS),
                        call(s -> s.completeTask("O-1", "T-1")), "TASK_COMPLETED"),
                Arguments.of("completeOrder", (Supplier<RepairOrder>) () -> {
                    RepairOrder order = orderIn(OrderStatus.IN_PROGRESS);
                    order.completeTask("T-1");
                    return order;
                }, call(s -> s.completeOrder("O-1")), "COMPLETED"),
                Arguments.of("cancel", fixture(OrderStatus.CREATED),
                        call(s -> s.cancel("O-1", "Client declined")), "CANCELLED"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("successfulOperations")
    @DisplayName("Given a stored order When an order operation succeeds Then the service loads it, applies the domain action and saves it once")
    void successfulOperationSavesOrder(String name, Supplier<RepairOrder> fixture, ServiceCall call, String expectedEvent) {
        RepairOrder order = fixture.get();
        when(repository.findById("O-1")).thenReturn(Optional.of(order));

        call.run(service);

        assertEquals(expectedEvent, order.getHistory().get(order.getHistory().size() - 1).getType());
        InOrder sequence = inOrder(repository);
        sequence.verify(repository).findById("O-1");
        sequence.verify(repository).save(order);
        verifyNoMoreInteractions(repository);
    }

    static Stream<Arguments> failingOperations() {
        return Stream.of(
                Arguments.of("approve empty order", (Supplier<RepairOrder>) CarServiceTest::emptyDiagnosedOrder,
                        call(s -> s.approve("O-1"))),
                Arguments.of("start without mechanic", (Supplier<RepairOrder>) CarServiceTest::approvedWithoutMechanic,
                        call(s -> s.startProgress("O-1"))),
                Arguments.of("assign incompatible mechanic", fixture(OrderStatus.CREATED),
                        call(s -> s.assignMechanic("O-1", "M-3"))),
                Arguments.of("complete created order", fixture(OrderStatus.CREATED),
                        call(s -> s.completeOrder("O-1"))),
                Arguments.of("modify completed order", fixture(OrderStatus.COMPLETED),
                        call(s -> s.addTask("O-1", task("T-9", Specialization.GENERAL)))),
                Arguments.of("cancel in-progress order", fixture(OrderStatus.IN_PROGRESS),
                        call(s -> s.cancel("O-1", "Client declined"))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("failingOperations")
    @DisplayName("Given a stored order When the domain rejects the operation Then the domain error reaches the caller and nothing is saved")
    void failedOperationIsNotSaved(String name, Supplier<RepairOrder> fixture, ServiceCall call) {
        RepairOrder order = fixture.get();
        when(repository.findById("O-1")).thenReturn(Optional.of(order));

        assertThrows(DomainException.class, () -> call.run(service));
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Given no stored order When an operation targets it Then a not-found error is raised and nothing is saved")
    void operationOnMissingOrderIsNotSaved() {
        when(repository.findById("O-404")).thenReturn(Optional.empty());

        DomainException error = assertThrows(DomainException.class, () -> service.approve("O-404"));

        assertEquals("Order O-404 not found", error.getMessage());
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Given an unknown mechanic id When it is assigned to an order Then a domain error is raised and the repository is not touched")
    void assignUnknownMechanicIsRejected() {
        String mechanicId = "M-404";

        DomainException error = assertThrows(DomainException.class, () -> service.assignMechanic("O-1", mechanicId));

        assertEquals("Mechanic M-404 not found", error.getMessage());
        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("Given a registered mechanic When the service assigns it to an order Then that directory mechanic is reserved by the order")
    void assignMechanicReservesDirectoryMechanic() {
        RepairOrder order = order();
        order.addTask(task("T-1", Specialization.GENERAL));
        when(repository.findById("O-1")).thenReturn(Optional.of(order));

        service.assignMechanic("O-1", "M-2");

        assertSame(petro, order.getMechanic());
        assertTrue(petro.isBusy());
    }

    @Test
    @DisplayName("Given a stored urgent order When its price is calculated Then the engine price is returned and nothing is saved")
    void calculatePriceUsesEngineWithoutSaving() {
        when(repository.findById("O-1")).thenReturn(Optional.of(standardOrder(OrderPriority.URGENT, client())));

        PriceResult price = service.calculatePrice("O-1");

        assertEquals(new PriceResult(new BigDecimal("250.00"), new BigDecimal("168.00"), new BigDecimal("418.00")), price);
        verify(repository, never()).save(any());
    }

    static Stream<Arguments> searches() {
        return Stream.of(
                Arguments.of("status", order(),
                        (Function<RepairOrderRepository, List<RepairOrder>>) r -> r.findByStatus(OrderStatus.APPROVED),
                        (Function<CarService, List<RepairOrder>>) s -> s.findOrdersByStatus(OrderStatus.APPROVED)),
                Arguments.of("vin", order(),
                        (Function<RepairOrderRepository, List<RepairOrder>>) r -> r.findByVin("VIN-7"),
                        (Function<CarService, List<RepairOrder>>) s -> s.findOrdersByVin("VIN-7")),
                Arguments.of("mechanic", order(),
                        (Function<RepairOrderRepository, List<RepairOrder>>) r -> r.findByMechanicId("M-7"),
                        (Function<CarService, List<RepairOrder>>) s -> s.findOrdersByMechanicId("M-7")));
    }

    @ParameterizedTest(name = "by {0}")
    @MethodSource("searches")
    @DisplayName("Given the repository holds a match When the service searches orders Then it forwards the same criterion and returns the repository result")
    void searchesForwardCriterion(String name, RepairOrder found,
                                  Function<RepairOrderRepository, List<RepairOrder>> repositorySearch,
                                  Function<CarService, List<RepairOrder>> serviceSearch) {
        when(repositorySearch.apply(repository)).thenReturn(List.of(found));

        List<RepairOrder> result = serviceSearch.apply(service);

        assertEquals(List.of(found), result);
    }

    @Test
    @DisplayName("Given a registered VIN When the same VIN is registered again Then a domain error is raised and the repository is not touched")
    void registerCarRejectsDuplicateVin() {
        String vin = "VIN-1";

        DomainException error = assertThrows(DomainException.class,
                () -> service.registerCar(vin, "Skoda", "Octavia", 2020, anna));

        assertEquals("A car with VIN 'VIN-1' is already registered.", error.getMessage());
        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("Given a client that was never registered When a car is registered for it Then a domain error is raised")
    void registerCarRejectsUnregisteredOwner() {
        Client stranger = new Client("C-9", "Stranger", "+380509999999");

        DomainException error = assertThrows(DomainException.class,
                () -> service.registerCar("VIN-9", "Skoda", "Octavia", 2020, stranger));

        assertEquals("Owner C-9 is not registered", error.getMessage());
    }

    @Test
    @DisplayName("Given a registered client id When another client with that id is registered Then a domain error is raised")
    void registerClientRejectsDuplicateId() {
        String id = "C-1";

        DomainException error = assertThrows(DomainException.class,
                () -> service.registerCorporateClient(id, "Oleh", "+380502223344", "FleetCo", BigDecimal.ONE, BigDecimal.ONE));

        assertEquals("Client C-1 is already registered", error.getMessage());
    }

    @Test
    @DisplayName("Given a registered mechanic id When another mechanic with that id is registered Then a domain error is raised")
    void registerMechanicRejectsDuplicateId() {
        String id = "M-2";

        DomainException error = assertThrows(DomainException.class,
                () -> service.registerMechanic(id, "Other", Specialization.ENGINE));

        assertEquals("Mechanic M-2 is already registered", error.getMessage());
    }

    private static Supplier<RepairOrder> fixture(OrderStatus status) {
        return () -> orderIn(status);
    }

    private static ServiceCall call(ServiceCall call) {
        return call;
    }

    private static RepairOrder emptyDiagnosedOrder() {
        RepairOrder order = order();
        order.diagnose("Nothing found");
        return order;
    }

    private static RepairOrder approvedWithoutMechanic() {
        RepairOrder order = order();
        order.addTask(task("T-1", Specialization.GENERAL));
        order.diagnose("Brake wear");
        order.approve();
        return order;
    }
}
