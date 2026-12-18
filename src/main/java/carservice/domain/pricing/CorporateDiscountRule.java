package carservice.domain.pricing;

import carservice.domain.model.Client;
import carservice.domain.model.RepairOrder;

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
