package com.frontline.tickets;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

// Sets the time to noon on 1 December 2026, so event 2 (23 January 2027) is always in the future
@TestConfiguration
class FixedClockConfig {

    @Bean
    @Primary
    Clock fixedClock() {
        return Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneId.of("Africa/Accra"));
    }
}
