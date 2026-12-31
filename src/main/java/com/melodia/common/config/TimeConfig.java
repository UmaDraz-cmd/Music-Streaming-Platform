package com.melodia.common.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The app's clock, in Pakistan time. Tests can replace it with a fixed time. */
@Configuration
public class TimeConfig {

    @Bean
    Clock clock() {
        return Clock.system(ZoneId.of("Asia/Karachi"));
    }
}
