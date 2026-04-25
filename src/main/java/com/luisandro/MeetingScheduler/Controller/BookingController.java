package com.luisandro.MeetingScheduler.Controller;

import com.luisandro.MeetingScheduler.Service.MeetingService;
import com.luisandro.MeetingScheduler.annotation.Idempotent;
import com.luisandro.MeetingScheduler.annotation.RateLimit;
import com.luisandro.MeetingScheduler.auth.AuthenticatedUser;
import com.luisandro.MeetingScheduler.dto.MeetingDtos.MeetingRequest;
import com.luisandro.MeetingScheduler.dto.MeetingDtos.MeetingResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
@Tag(name = "Meetings")
public class BookingController {

    private final MeetingService meetingService;

    @PostMapping
    @Idempotent
    @Operation(summary = "Create a meeting booking")
    public MeetingResponse create(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody MeetingRequest request) {
        return meetingService.create(user, request);
    }

    @GetMapping
    @RateLimit(requests = 60, seconds = 60)
    @Operation(summary = "List meetings visible to the current user")
    public List<MeetingResponse> list(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to
    ) {
        return meetingService.list(user, from, to);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get meeting details")
    public MeetingResponse get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return meetingService.get(user, id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a meeting")
    public MeetingResponse update(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long id,
            @Valid @RequestBody MeetingRequest request
    ) {
        return meetingService.update(user, id, request);
    }

    @PostMapping("/{id}/cancel")
    @Idempotent
    @Operation(summary = "Cancel a meeting")
    public MeetingResponse cancel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id) {
        return meetingService.cancel(user, id);
    }
}
