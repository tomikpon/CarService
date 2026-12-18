package carservice.api.dto;

import carservice.domain.enumerate.OrderPriority;
import carservice.domain.enumerate.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderSummaryResponseDto(
        String id,
        String vin,
        OrderPriority priority,
        OrderStatus status,
        String mechanicId,
        BigDecimal finalPrice,
        Instant completedAt) {
}
