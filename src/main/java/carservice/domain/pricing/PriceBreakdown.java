package carservice.domain.pricing;

import carservice.domain.exception.DomainException;

import java.math.BigDecimal;

public record PriceBreakdown(BigDecimal parts, BigDecimal labor) {

    public PriceBreakdown {
        if (parts == null || labor == null) {
            throw new DomainException("Price breakdown parts and labor must not be null");
        }
    }
}
