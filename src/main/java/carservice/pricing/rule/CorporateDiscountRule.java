package carservice.pricing.rule;

import carservice.domain.Client;
import carservice.domain.RepairOrder;
import carservice.pricing.PriceBreakdown;
import carservice.pricing.PricingRule;

import java.math.BigDecimal;

public class CorporateDiscountRule implements PricingRule {

    @Override
    public PriceBreakdown apply(RepairOrder order, PriceBreakdown current) {
        Client owner = order.getCar().getOwner();
        return new PriceBreakdown(
                discount(current.parts(), owner.getPartsDiscountPercent()),
                discount(current.labor(), owner.getLaborDiscountPercent()));
    }

    private static BigDecimal discount(BigDecimal amount, BigDecimal percent) {
        return amount.multiply(BigDecimal.ONE.subtract(percent.movePointLeft(2)));
    }
}
