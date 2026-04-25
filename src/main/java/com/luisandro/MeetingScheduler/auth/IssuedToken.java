package com.luisandro.MeetingScheduler.auth;

import java.time.OffsetDateTime;

public record IssuedToken(
        String token,
        OffsetDateTime expiresAt
) {
}
