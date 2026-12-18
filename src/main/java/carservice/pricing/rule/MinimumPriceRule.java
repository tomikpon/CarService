package carservice.pricing.rule;

import carservice.domain.RepairOrder;
import carservice.exception.DomainMessages;
import carservice.exception.InvalidArgumentException;
import carservice.pricing.PriceBreakdown;
import carservice.pricing.PricingRule;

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
