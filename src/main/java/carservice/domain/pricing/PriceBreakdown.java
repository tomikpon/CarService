package carservice.domain.pricing;

import carservice.domain.exception.DomainMessages;
import carservice.domain.exception.InvalidArgumentException;

import java.math.BigDecimal;

public record PriceBreakdown(BigDecimal parts, BigDecimal labor) {

    public PriceBreakdown {
        if (parts == null || labor == null) {
            throw new InvalidArgumentException(DomainMessages.PRICE_BREAKDOWN_REQUIRED);
        }
    }
}
