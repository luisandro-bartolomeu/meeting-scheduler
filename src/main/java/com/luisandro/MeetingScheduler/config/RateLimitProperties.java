package com.luisandro.MeetingScheduler.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.rate-limit")
public record RateLimitProperties(
        int defaultCapacity,
        Duration defaultWindow,
        int authCapacity,
        Duration authWindow
) {
}
