package carservice.domain.pricing;

import carservice.domain.exception.DomainException;
import carservice.domain.exception.DomainMessages;
import carservice.domain.exception.InvalidArgumentException;
import carservice.domain.model.RepairOrder;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

public class PricingRuleEngine {

    private final List<PricingRule> rules;

    public PricingRuleEngine(List<PricingRule> rules) {
        if (rules == null) {
            throw new InvalidArgumentException(DomainMessages.PRICING_RULES_REQUIRED);
        }
        if (rules.stream().anyMatch(Objects::isNull)) {
            throw new InvalidArgumentException(DomainMessages.PRICING_RULES_CONTAIN_NULL);
        }
        this.rules = List.copyOf(rules);
    }

    public PriceResult calculate(RepairOrder order) {
        if (order == null) {
            throw new InvalidArgumentException(DomainMessages.ORDER_TO_PRICE_REQUIRED);
        }
        PriceBreakdown base = new PriceBreakdown(order.getBaseParts(), order.getBaseLabor());
        PriceBreakdown current = rules.stream()
                .reduce(base, (price, rule) -> applyRule(rule, order, price), (left, right) -> right);
        BigDecimal parts = current.parts().setScale(2, RoundingMode.HALF_UP);
        BigDecimal labor = current.labor().setScale(2, RoundingMode.HALF_UP);
        return new PriceResult(parts, labor, parts.add(labor));
    }

    private static PriceBreakdown applyRule(PricingRule rule, RepairOrder order, PriceBreakdown current) {
        PriceBreakdown next = rule.apply(order, current);
        if (next == null) {
            throw new DomainException(String.format(DomainMessages.PRICING_RULE_NO_RESULT, order.getId()));
        }
        return next;
    }
}
