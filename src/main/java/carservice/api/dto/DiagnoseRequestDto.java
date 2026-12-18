package carservice.api.dto;

import carservice.exception.ApiMessages;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DiagnoseRequestDto(
        @NotBlank(message = ApiMessages.BLANK)
        @Size(max = ApiLimits.NOTE_LENGTH, message = ApiMessages.TOO_LONG)
        String notes) {
}
