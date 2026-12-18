package carservice.domain.pricing;

import carservice.domain.exception.DomainMessages;
import carservice.domain.exception.InvalidArgumentException;
import carservice.domain.model.RepairOrder;

import java.math.BigDecimal;

public class MinimumPriceRule implements PricingRule {

    public static final BigDecimal DEFAULT_MINIMUM = new BigDecimal("100.00");

    private final BigDecimal minimum;

    public MinimumPriceRule() {
        this(DEFAULT_MINIMUM);
    }

    public MinimumPriceRule(BigDecimal minimum) {
        if (minimum == null || minimum.signum() < 0) {
            throw new InvalidArgumentException(DomainMessages.MINIMUM_PRICE_INVALID);
        }
        this.minimum = minimum;
    }

    @Override
    public PriceBreakdown apply(RepairOrder order, PriceBreakdown current) {
        BigDecimal shortfall = minimum.subtract(current.parts().add(current.labor()));
        if (shortfall.signum() <= 0) {
            return current;
        }
        return new PriceBreakdown(current.parts(), current.labor().add(shortfall));
    }
}
