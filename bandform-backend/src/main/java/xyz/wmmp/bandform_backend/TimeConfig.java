package xyz.wmmp.bandform_backend;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

@Configuration
public class TimeConfig {

    /** Injected wherever "now" matters (invitation expiry), so tests can fix the time. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /** Background jobs (AutoMatchExpiryJob). Tests switch this off to avoid timing noise. */
    @Configuration
    @EnableScheduling
    @ConditionalOnProperty(prefix = "app.scheduling", name = "enabled", havingValue = "true", matchIfMissing = true)
    static class SchedulingConfig {}
}
