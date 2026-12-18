package carservice.domain.pricing;

import carservice.domain.exception.DomainException;
import carservice.domain.model.RepairOrder;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

public class PricingRuleEngine {

    private final List<PricingRule> rules;

    public PricingRuleEngine(List<PricingRule> rules) {
        if (rules == null) {
            throw new DomainException("Pricing rules must not be null");
        }
        if (rules.stream().anyMatch(Objects::isNull)) {
            throw new DomainException("Pricing rules must not contain null");
        }
        this.rules = List.copyOf(rules);
    }

    public PriceResult calculate(RepairOrder order) {
        if (order == null) {
            throw new DomainException("Order to price must not be null");
        }
        PriceBreakdown current = new PriceBreakdown(order.getBaseParts(), order.getBaseLabor());
        for (PricingRule rule : rules) {
            current = rule.apply(order, current);
            if (current == null) {
                throw new DomainException("Pricing rule returned no price for order " + order.getId());
            }
        }
        BigDecimal parts = current.parts().setScale(2, RoundingMode.HALF_UP);
        BigDecimal labor = current.labor().setScale(2, RoundingMode.HALF_UP);
        return new PriceResult(parts, labor, parts.add(labor));
    }
}
