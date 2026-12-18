package carservice.api.dto;

import carservice.exception.ApiMessages;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateCorporateClientRequestDto(
        @NotBlank(message = ApiMessages.BLANK)
        @Size(max = ApiLimits.ID_LENGTH, message = ApiMessages.TOO_LONG)
        String id,

        @NotBlank(message = ApiMessages.BLANK)
        @Size(max = ApiLimits.NAME_LENGTH, message = ApiMessages.TOO_LONG)
        String fullName,

        @NotBlank(message = ApiMessages.BLANK)
        @Size(max = ApiLimits.PHONE_LENGTH, message = ApiMessages.TOO_LONG)
        String phone,

        @NotBlank(message = ApiMessages.BLANK)
        @Size(max = ApiLimits.NAME_LENGTH, message = ApiMessages.TOO_LONG)
        String companyName,

        @NotNull(message = ApiMessages.REQUIRED)
        @DecimalMin(value = ApiLimits.MIN_PERCENT, message = ApiMessages.PERCENT_OUT_OF_RANGE)
        @DecimalMax(value = ApiLimits.MAX_PERCENT, message = ApiMessages.PERCENT_OUT_OF_RANGE)
        @Digits(integer = ApiLimits.PERCENT_INTEGER_DIGITS, fraction = ApiLimits.FRACTION_DIGITS, message = ApiMessages.TOO_MANY_DIGITS)
        BigDecimal laborDiscountPercent,

        @NotNull(message = ApiMessages.REQUIRED)
        @DecimalMin(value = ApiLimits.MIN_PERCENT, message = ApiMessages.PERCENT_OUT_OF_RANGE)
        @DecimalMax(value = ApiLimits.MAX_PERCENT, message = ApiMessages.PERCENT_OUT_OF_RANGE)
        @Digits(integer = ApiLimits.PERCENT_INTEGER_DIGITS, fraction = ApiLimits.FRACTION_DIGITS, message = ApiMessages.TOO_MANY_DIGITS)
        BigDecimal partsDiscountPercent) {
}
