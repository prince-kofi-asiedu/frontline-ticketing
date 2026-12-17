package com.frontline.tickets;

import static org.assertj.core.api.Assertions.assertThat;

import com.frontline.tickets.config.ClockConfig;
import java.time.Clock;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class ClockConfigTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(ClockConfig.class);

    @Test
    void usesGhanaTimeByDefault() {
        runner.run(context -> assertThat(context.getBean(Clock.class).getZone())
                .isEqualTo(ZoneId.of("Africa/Accra")));
    }

    @Test
    void usesTheConfiguredTimeZone() {
        runner.withPropertyValues("tickets.time-zone=Asia/Tokyo")
                .run(context -> assertThat(context.getBean(Clock.class).getZone())
                        .isEqualTo(ZoneId.of("Asia/Tokyo")));
    }

    @Test
    void doesNotStartWithAnUnknownTimeZone() {
        runner.withPropertyValues("tickets.time-zone=Africa/Nowhere")
                .run(context -> assertThat(context).hasFailed());
    }
}
