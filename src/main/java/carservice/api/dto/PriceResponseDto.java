package carservice.api.dto;

import java.math.BigDecimal;

public record PriceResponseDto(
        BigDecimal parts,
        BigDecimal labor,
        BigDecimal total) {
}
