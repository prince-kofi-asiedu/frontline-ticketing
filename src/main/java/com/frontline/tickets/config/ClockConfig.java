package com.frontline.tickets.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfig {

    // Event start times have no time zone. They are local times in Ghana, wherever the server runs.
    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("Africa/Accra"));
    }
}
