package carservice.api.dto;

import carservice.domain.enumerate.OrderPriority;
import carservice.domain.enumerate.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponseDto(
        String id,
        String vin,
        OrderPriority priority,
        OrderStatus status,
        String mechanicId,
        List<TaskResponseDto> tasks,
        List<OrderEventResponseDto> history,
        BigDecimal finalPrice,
        Instant completedAt) {
}
