package com.luisandro.MeetingScheduler.dto;

import java.time.OffsetDateTime;

public final class AuthResponses {

    private AuthResponses() {
    }

    public record UserProfileResponse(
            Long id,
            String email,
            String fullName,
            String role
    ) {
    }

    public record TokenResponse(
            String accessToken,
            String tokenType,
            OffsetDateTime expiresAt,
            UserProfileResponse user
    ) {
    }
}
