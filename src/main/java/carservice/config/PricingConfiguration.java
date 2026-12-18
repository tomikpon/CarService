package carservice.config;

import carservice.domain.pricing.CorporateDiscountRule;
import carservice.domain.pricing.MinimumPriceRule;
import carservice.domain.pricing.PricingRuleEngine;
import carservice.domain.pricing.UrgentSurchargeRule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.List;

@Configuration
public class PricingConfiguration {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public PricingRuleEngine pricingRuleEngine() {
        return new PricingRuleEngine(List.of(new UrgentSurchargeRule(), new CorporateDiscountRule(), new MinimumPriceRule()));
    }
}
