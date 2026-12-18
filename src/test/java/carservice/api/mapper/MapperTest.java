package carservice.api.mapper;

import carservice.api.dto.ClientResponseDto;
import carservice.api.dto.OrderResponseDto;
import carservice.api.dto.OrderSummaryResponseDto;
import carservice.api.dto.TaskResponseDto;
import carservice.domain.RepairOrder;
import carservice.domain.enumerate.OrderStatus;
import carservice.domain.enumerate.Specialization;
import carservice.domain.enumerate.TaskStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static carservice.Fixtures.COMPLETED_AT;
import static carservice.Fixtures.client;
import static carservice.Fixtures.corporateClient;
import static carservice.Fixtures.order;
import static carservice.Fixtures.orderIn;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MapperTest {

    private final ClientMapper clientMapper = new ClientMapper();
    private final OrderMapper orderMapper = new OrderMapper();

    @Test
    @DisplayName("Given a private and a corporate client When they are mapped Then only the corporate one has a company and discounts")
    void clientsAreMapped() {
        assertEquals(new ClientResponseDto("C-1", "Anna Koval", "+380501112233", null, BigDecimal.ZERO, BigDecimal.ZERO),
                clientMapper.toResponse(client()));
        assertEquals(new ClientResponseDto("C-2", "Oleh Bondar", "+380502223344", "FleetCo", new BigDecimal("20"), new BigDecimal("10")),
                clientMapper.toResponse(corporateClient("20", "10")));
    }

    @Test
    @DisplayName("Given a completed order When it is mapped Then relations become ids and tasks, history, price and time are kept")
    void completedOrderIsMapped() {
        RepairOrder order = orderIn(OrderStatus.COMPLETED);

        OrderResponseDto response = orderMapper.toResponse(order);

        assertEquals("VIN-O-1", response.vin());
        assertEquals("M-1", response.mechanicId());
        assertEquals(List.of(new TaskResponseDto("T-1", "Task T-1", new BigDecimal("10.00"), new BigDecimal("20.00"),
                Specialization.GENERAL, TaskStatus.COMPLETED)), response.tasks());
        assertEquals(order.getHistory().size(), response.history().size());
        assertEquals(new BigDecimal("390.00"), response.finalPrice());
        assertEquals(COMPLETED_AT, response.completedAt());
    }

    @Test
    @DisplayName("Given an order without a mechanic When it is mapped Then the mechanic id, price and completion time are empty")
    void newOrderIsMapped() {
        OrderSummaryResponseDto summary = orderMapper.toSummary(order());

        assertEquals(OrderStatus.CREATED, summary.status());
        assertNull(summary.mechanicId());
        assertNull(summary.finalPrice());
        assertNull(summary.completedAt());
    }
}
