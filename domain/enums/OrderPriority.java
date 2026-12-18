package carservice.domain.enums;

import java.math.BigDecimal;

public enum OrderPriority {
    NORMAL(BigDecimal.ONE),
    URGENT(new BigDecimal("1.2"));

    private final BigDecimal laborMultiplier;

    OrderPriority(BigDecimal laborMultiplier) {
        this.laborMultiplier = laborMultiplier;
    }

    public BigDecimal getLaborMultiplier() {
        return laborMultiplier;
    }
}
