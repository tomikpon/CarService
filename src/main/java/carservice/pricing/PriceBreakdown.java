package carservice.pricing;

import carservice.exception.DomainMessages;
import carservice.exception.InvalidArgumentException;

import java.math.BigDecimal;

public record PriceBreakdown(BigDecimal parts, BigDecimal labor) {

    public PriceBreakdown {
        if (parts == null || labor == null) {
            throw new InvalidArgumentException(DomainMessages.PRICE_BREAKDOWN_REQUIRED);
        }
    }
}
