package com.luisandro.MeetingScheduler.auth;

import com.luisandro.MeetingScheduler.Models.UserRole;

public record AuthenticatedUser(
        Long id,
        String email,
        String fullName,
        UserRole role
) {
}
