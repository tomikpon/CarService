package carservice.api.dto;

import carservice.domain.enumerate.Specialization;
import carservice.domain.enumerate.TaskStatus;

import java.math.BigDecimal;

public record TaskResponseDto(
        String id,
        String description,
        BigDecimal partsCost,
        BigDecimal laborCost,
        Specialization requiredSpecialization,
        TaskStatus status) {
}
