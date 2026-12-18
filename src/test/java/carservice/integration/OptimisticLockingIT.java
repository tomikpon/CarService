package carservice.integration;

import carservice.domain.enums.OrderPriority;
import carservice.domain.enums.OrderStatus;
import carservice.domain.model.Mechanic;
import carservice.domain.model.RepairOrder;
import carservice.repository.MechanicRepository;
import carservice.repository.RepairOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OptimisticLockingIT extends IntegrationTest {

    @Autowired
    private RepairOrderRepository orderRepository;

    @Autowired
    private MechanicRepository mechanicRepository;

    private TransactionTemplate firstTransaction;
    private TransactionTemplate secondTransaction;

    @Autowired
    void setTransactionManager(PlatformTransactionManager transactionManager) {
        firstTransaction = new TransactionTemplate(transactionManager);
        secondTransaction = new TransactionTemplate(transactionManager);
        secondTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @BeforeEach
    void setUp() {
        registerReferenceData();
    }

    @Test
    @DisplayName("Given two transactions editing one order When the stale one commits last Then the conflict is detected and the first commit is kept")
    void staleOrderUpdateIsRejected() {
        orderService.createOrder("O-1", VIN, OrderPriority.NORMAL);
        long versionBefore = orderService.getOrder("O-1").getVersion();

        assertThrows(ObjectOptimisticLockingFailureException.class, () -> firstTransaction.executeWithoutResult(status -> {
            RepairOrder stale = orderRepository.findById("O-1").orElseThrow();
            secondTransaction.executeWithoutResult(inner -> orderService.diagnose("O-1", "Brake wear"));
            stale.cancel("Client declined");
        }));

        RepairOrder stored = orderService.getOrder("O-1");
        assertEquals(OrderStatus.DIAGNOSED, stored.getStatus());
        assertEquals(versionBefore + 1, stored.getVersion());
    }

    @Test
    @DisplayName("Given a rejected stale update When the order is reloaded and the change is retried Then the retry succeeds")
    void retryAfterReloadSucceeds() {
        orderService.createOrder("O-1", VIN, OrderPriority.NORMAL);
        assertThrows(ObjectOptimisticLockingFailureException.class, () -> firstTransaction.executeWithoutResult(status -> {
            RepairOrder stale = orderRepository.findById("O-1").orElseThrow();
            secondTransaction.executeWithoutResult(inner -> orderService.diagnose("O-1", "Brake wear"));
            stale.cancel("Client declined");
        }));

        orderService.cancel("O-1", "Client declined");

        assertEquals(OrderStatus.CANCELLED, orderService.getOrder("O-1").getStatus());
    }

    @Test
    @DisplayName("Given two transactions assigning one free mechanic to different orders When both commit Then only one assignment is stored")
    void concurrentMechanicAssignmentIsRejected() {
        createApprovedOrder("O-1", VIN, OrderPriority.NORMAL);
        createApprovedOrder("O-2", VIN, OrderPriority.NORMAL);

        assertThrows(ObjectOptimisticLockingFailureException.class, () -> firstTransaction.executeWithoutResult(status -> {
            RepairOrder first = orderRepository.findById("O-1").orElseThrow();
            Mechanic staleMechanic = mechanicRepository.findById("M-1").orElseThrow();
            secondTransaction.executeWithoutResult(inner -> orderService.assignMechanic("O-2", "M-1"));
            first.assignMechanic(staleMechanic);
        }));

        assertEquals(List.of("O-2"), orderService.findOrdersByMechanicId("M-1").stream().map(RepairOrder::getId).toList());
        assertTrue(registrationService.findMechanic("M-1").orElseThrow().isBusy());
        assertNull(orderService.getOrder("O-1").getMechanic());
    }
}
