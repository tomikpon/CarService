package carservice.domain.pricing;

import java.math.BigDecimal;

public record PriceResult(BigDecimal parts, BigDecimal labor, BigDecimal total) {
}
