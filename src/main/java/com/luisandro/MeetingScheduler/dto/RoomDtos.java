package com.luisandro.MeetingScheduler.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public final class RoomDtos {

    private RoomDtos() {
    }

    public record RoomRequest(
            @NotBlank String name,
            @NotBlank String location,
            @Min(1) int capacity,
            String resources
    ) {
    }

    public record RoomResponse(
            Long id,
            String name,
            String location,
            Integer capacity,
            String resources
    ) {
    }
}
