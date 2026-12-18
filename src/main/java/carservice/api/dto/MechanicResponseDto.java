package carservice.api.dto;

import carservice.domain.enumerate.Specialization;

public record MechanicResponseDto(
        String id,
        String fullName,
        Specialization specialization,
        boolean busy) {
}
