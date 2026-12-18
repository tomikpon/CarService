package carservice.api.dto;

import java.time.LocalDateTime;

public record OrderEventResponseDto(
        LocalDateTime timestamp,
        String type,
        String description) {
}
