package carservice.pricing;

import carservice.domain.RepairOrder;

public interface PricingRule {

    PriceBreakdown apply(RepairOrder order, PriceBreakdown current);
}
