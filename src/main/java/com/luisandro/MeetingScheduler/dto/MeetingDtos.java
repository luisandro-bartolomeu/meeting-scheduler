package com.luisandro.MeetingScheduler.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import java.util.List;

public final class MeetingDtos {

    private MeetingDtos() {
    }

    public record MeetingRequest(
            @NotBlank String title,
            String description,
            @NotNull Long roomId,
            @NotNull @Future OffsetDateTime startTime,
            @NotNull @Future OffsetDateTime endTime,
            @NotEmpty List<Long> participantIds
    ) {
    }

    public record UserSummary(
            Long id,
            String email,
            String fullName
    ) {
    }

    public record ParticipantResponse(
            Long userId,
            String email,
            String fullName,
            String attendanceStatus
    ) {
    }

    public record MeetingResponse(
            Long id,
            String title,
            String description,
            String status,
            OffsetDateTime startTime,
            OffsetDateTime endTime,
            UserSummary organizer,
            RoomDtos.RoomResponse room,
            List<ParticipantResponse> participants
    ) {
    }
}
