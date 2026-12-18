package carservice.api.dto;

import carservice.exception.ApiMessages;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateCarRequestDto(
        @NotBlank(message = ApiMessages.BLANK)
        @Size(max = ApiLimits.ID_LENGTH, message = ApiMessages.TOO_LONG)
        String vin,

        @NotBlank(message = ApiMessages.BLANK)
        @Size(max = ApiLimits.CAR_TEXT_LENGTH, message = ApiMessages.TOO_LONG)
        String brand,

        @NotBlank(message = ApiMessages.BLANK)
        @Size(max = ApiLimits.CAR_TEXT_LENGTH, message = ApiMessages.TOO_LONG)
        String model,

        @NotNull(message = ApiMessages.REQUIRED)
        Integer year,

        @NotBlank(message = ApiMessages.BLANK)
        @Size(max = ApiLimits.ID_LENGTH, message = ApiMessages.TOO_LONG)
        String ownerId) {
}
