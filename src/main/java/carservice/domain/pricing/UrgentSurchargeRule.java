package carservice.domain.pricing;

import carservice.domain.enums.OrderPriority;
import carservice.domain.model.RepairOrder;

import java.math.BigDecimal;

public class UrgentSurchargeRule implements PricingRule {

    private static final BigDecimal LABOR_MULTIPLIER = new BigDecimal("1.20");

    @Override
    public PriceBreakdown apply(RepairOrder order, PriceBreakdown current) {
        if (order.getPriority() != OrderPriority.URGENT) {
            return current;
        }
        return new PriceBreakdown(current.parts(), current.labor().multiply(LABOR_MULTIPLIER));
    }
}
