package com.luisandro.MeetingScheduler.Controller;

import com.luisandro.MeetingScheduler.Service.RoomService;
import com.luisandro.MeetingScheduler.annotation.Idempotent;
import com.luisandro.MeetingScheduler.annotation.RateLimit;
import com.luisandro.MeetingScheduler.dto.RoomDtos.RoomRequest;
import com.luisandro.MeetingScheduler.dto.RoomDtos.RoomResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
@Tag(name = "Rooms")
public class RoomController {

    private final RoomService roomService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Idempotent
    @Operation(summary = "Create a room")
    public RoomResponse create(@Valid @RequestBody RoomRequest request) {
        return roomService.create(request);
    }

    @GetMapping
    @RateLimit
    @Operation(summary = "List all rooms")
    public List<RoomResponse> listAll() {
        return roomService.listAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get room by id")
    public RoomResponse getById(@PathVariable Long id) {
        return roomService.getById(id);
    }

    @GetMapping("/available")
    @Operation(summary = "List rooms currently available")
    public List<RoomResponse> getAvailableNow() {
        return roomService.getAvailableRoomsNow();
    }
}
