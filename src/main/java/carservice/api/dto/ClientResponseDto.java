package carservice.api.dto;

import java.math.BigDecimal;

public record ClientResponseDto(
        String id,
        String fullName,
        String phone,
        String companyName,
        BigDecimal laborDiscountPercent,
        BigDecimal partsDiscountPercent) {
}
