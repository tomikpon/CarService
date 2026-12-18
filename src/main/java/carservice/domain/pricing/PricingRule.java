package carservice.domain.pricing;

import carservice.domain.model.RepairOrder;

public interface PricingRule {

    PriceBreakdown apply(RepairOrder order, PriceBreakdown current);
}
