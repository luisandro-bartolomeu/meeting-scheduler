package com.luisandro.MeetingScheduler.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(
        Duration tokenTtl,
        String bootstrapAdminEmail,
        String bootstrapAdminPassword,
        boolean bootstrapAdminEnabled
) {
}
