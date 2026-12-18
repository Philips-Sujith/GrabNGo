package com.grabngo.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class TimeConfig {

    @Value("${app.canteen.timezone:Asia/Kolkata}")
    private String timezone;

    @Bean
    public ZoneId canteenZoneId() {
        return ZoneId.of(timezone);
    }

    @Bean
    public Clock canteenClock(ZoneId canteenZoneId) {
        return Clock.system(canteenZoneId);
    }
}
