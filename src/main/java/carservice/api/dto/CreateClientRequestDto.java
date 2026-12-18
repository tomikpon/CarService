package carservice.api.dto;

import carservice.exception.ApiMessages;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateClientRequestDto(
        @NotBlank(message = ApiMessages.BLANK)
        @Size(max = ApiLimits.ID_LENGTH, message = ApiMessages.TOO_LONG)
        String id,

        @NotBlank(message = ApiMessages.BLANK)
        @Size(max = ApiLimits.NAME_LENGTH, message = ApiMessages.TOO_LONG)
        String fullName,

        @NotBlank(message = ApiMessages.BLANK)
        @Size(max = ApiLimits.PHONE_LENGTH, message = ApiMessages.TOO_LONG)
        String phone) {
}
