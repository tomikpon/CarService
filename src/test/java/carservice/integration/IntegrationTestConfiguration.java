package carservice.integration;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

@TestConfiguration(proxyBeanMethods = false)
class IntegrationTestConfiguration {

    static final Instant FIXED_NOW = Instant.parse("2026-12-02T12:00:00Z");

    @Bean
    @Primary
    Clock integrationTestClock() {
        return Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
    }
}
