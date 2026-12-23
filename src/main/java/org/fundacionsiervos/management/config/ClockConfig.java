package org.fundacionsiervos.management.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

/** The clock is a bean so that date rules can be tested. Its zone is the server's (TZ variable in Docker). */
@Configuration
@EnableScheduling
public class ClockConfig {
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
