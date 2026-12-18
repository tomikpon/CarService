package carservice.api.dto;

import carservice.domain.enumerate.Specialization;
import carservice.exception.ApiMessages;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AddTaskRequestDto(
        @NotBlank(message = ApiMessages.BLANK)
        @Size(max = ApiLimits.ID_LENGTH, message = ApiMessages.TOO_LONG)
        String id,

        @NotBlank(message = ApiMessages.BLANK)
        @Size(max = ApiLimits.DESCRIPTION_LENGTH, message = ApiMessages.TOO_LONG)
        String description,

        @NotNull(message = ApiMessages.REQUIRED)
        @PositiveOrZero(message = ApiMessages.NEGATIVE)
        @Digits(integer = ApiLimits.MONEY_INTEGER_DIGITS, fraction = ApiLimits.FRACTION_DIGITS, message = ApiMessages.TOO_MANY_DIGITS)
        BigDecimal partsCost,

        @NotNull(message = ApiMessages.REQUIRED)
        @PositiveOrZero(message = ApiMessages.NEGATIVE)
        @Digits(integer = ApiLimits.MONEY_INTEGER_DIGITS, fraction = ApiLimits.FRACTION_DIGITS, message = ApiMessages.TOO_MANY_DIGITS)
        BigDecimal laborCost,

        @NotNull(message = ApiMessages.REQUIRED)
        Specialization requiredSpecialization) {
}
