package carservice.domain.pricing;

import carservice.domain.model.RepairOrder;

import java.math.BigDecimal;

class FlatFeeRule implements PricingRule {

    private static final BigDecimal FEE = new BigDecimal("10.00");

    @Override
    public PriceBreakdown apply(RepairOrder order, PriceBreakdown current) {
        return new PriceBreakdown(current.parts(), current.labor().add(FEE));
    }
}
