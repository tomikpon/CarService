package carservice.api.dto;

import carservice.exception.ApiMessages;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AssignMechanicRequestDto(
        @NotBlank(message = ApiMessages.BLANK)
        @Size(max = ApiLimits.ID_LENGTH, message = ApiMessages.TOO_LONG)
        String mechanicId) {
}
