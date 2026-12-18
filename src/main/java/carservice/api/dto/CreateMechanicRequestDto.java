package carservice.api.dto;

import carservice.domain.enumerate.Specialization;
import carservice.exception.ApiMessages;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateMechanicRequestDto(
        @NotBlank(message = ApiMessages.BLANK)
        @Size(max = ApiLimits.ID_LENGTH, message = ApiMessages.TOO_LONG)
        String id,

        @NotBlank(message = ApiMessages.BLANK)
        @Size(max = ApiLimits.NAME_LENGTH, message = ApiMessages.TOO_LONG)
        String fullName,

        @NotNull(message = ApiMessages.REQUIRED)
        Specialization specialization) {
}
