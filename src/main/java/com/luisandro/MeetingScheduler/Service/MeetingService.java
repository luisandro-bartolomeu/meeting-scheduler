package com.luisandro.MeetingScheduler.Service;

import com.luisandro.MeetingScheduler.Models.AttendanceStatus;
import com.luisandro.MeetingScheduler.Models.Meeting;
import com.luisandro.MeetingScheduler.Models.MeetingParticipant;
import com.luisandro.MeetingScheduler.Models.MeetingStatus;
import com.luisandro.MeetingScheduler.Models.Room;
import com.luisandro.MeetingScheduler.Models.User;
import com.luisandro.MeetingScheduler.Models.UserRole;
import com.luisandro.MeetingScheduler.Repositories.MeetingRepository;
import com.luisandro.MeetingScheduler.Repositories.UserRepository;
import com.luisandro.MeetingScheduler.auth.AuthenticatedUser;
import com.luisandro.MeetingScheduler.dto.MeetingDtos.MeetingRequest;
import com.luisandro.MeetingScheduler.dto.MeetingDtos.MeetingResponse;
import com.luisandro.MeetingScheduler.dto.MeetingDtos.ParticipantResponse;
import com.luisandro.MeetingScheduler.dto.MeetingDtos.UserSummary;
import com.luisandro.MeetingScheduler.exception.ApiException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MeetingService {

    private final MeetingRepository meetingRepository;
    private final RoomService roomService;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<MeetingResponse> list(AuthenticatedUser currentUser, OffsetDateTime from, OffsetDateTime to) {
        return meetingRepository.findVisibleForUser(currentUser.email(), from, to).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public MeetingResponse get(AuthenticatedUser currentUser, Long meetingId) {
        Meeting meeting = findDetailed(meetingId);
        ensureVisible(currentUser, meeting);
        return toResponse(meeting);
    }

    @Transactional
    public MeetingResponse create(AuthenticatedUser currentUser, MeetingRequest request) {
        validateWindow(request.startTime(), request.endTime());
        User organizer = findUser(currentUser.id());
        Room room = roomService.findEntity(request.roomId());
        List<User> participants = resolveParticipants(request.participantIds(), organizer.getId());
        validateConflicts(null, organizer, room, participants, request.startTime(), request.endTime());
        validateCapacity(room, participants.size() + 1);

        Meeting meeting = new Meeting();
        meeting.setTitle(request.title());
        meeting.setDescription(request.description());
        meeting.setOrganizer(organizer);
        meeting.setRoom(room);
        meeting.setStartTime(request.startTime());
        meeting.setEndTime(request.endTime());
        meeting.setStatus(MeetingStatus.SCHEDULED);
        meeting.replaceParticipants(buildParticipants(meeting, participants));
        meetingRepository.save(meeting);
        return toResponse(findDetailed(meeting.getId()));
    }

    @Transactional
    public MeetingResponse update(AuthenticatedUser currentUser, Long meetingId, MeetingRequest request) {
        validateWindow(request.startTime(), request.endTime());
        Meeting meeting = findDetailed(meetingId);
        ensureOwnerOrAdmin(currentUser, meeting);

        Room room = roomService.findEntity(request.roomId());
        List<User> participants = resolveParticipants(request.participantIds(), meeting.getOrganizer().getId());
        validateConflicts(meeting.getId(), meeting.getOrganizer(), room, participants, request.startTime(), request.endTime());
        validateCapacity(room, participants.size() + 1);

        meeting.setTitle(request.title());
        meeting.setDescription(request.description());
        meeting.setRoom(room);
        meeting.setStartTime(request.startTime());
        meeting.setEndTime(request.endTime());
        meeting.replaceParticipants(buildParticipants(meeting, participants));
        return toResponse(findDetailed(meeting.getId()));
    }

    @Transactional
    public MeetingResponse cancel(AuthenticatedUser currentUser, Long meetingId) {
        Meeting meeting = findDetailed(meetingId);
        ensureOwnerOrAdmin(currentUser, meeting);
        meeting.setStatus(MeetingStatus.CANCELLED);
        return toResponse(meeting);
    }

    private Meeting findDetailed(Long meetingId) {
        return meetingRepository.findDetailedById(meetingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Meeting not found."));
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));
    }

    private List<User> resolveParticipants(List<Long> participantIds, Long organizerId) {
        Set<Long> ids = new LinkedHashSet<>(participantIds);
        ids.remove(organizerId);
        List<User> participants = userRepository.findByIdIn(ids);
        if (participants.size() != ids.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "One or more participants do not exist.");
        }
        return participants;
    }

    private void validateWindow(OffsetDateTime startTime, OffsetDateTime endTime) {
        if (!endTime.isAfter(startTime)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Meeting end time must be after start time.");
        }
    }

    private void validateCapacity(Room room, int headcount) {
        if (headcount > room.getCapacity()) {
            throw new ApiException(HttpStatus.CONFLICT, "Room capacity exceeded for the requested meeting.");
        }
    }

    private void validateConflicts(Long meetingId, User organizer, Room room, List<User> participants,
                                   OffsetDateTime startTime, OffsetDateTime endTime) {
        if (meetingRepository.existsRoomConflict(room.getId(), startTime, endTime, meetingId)) {
            throw new ApiException(HttpStatus.CONFLICT, "Room is already booked for the requested time range.");
        }
        if (meetingRepository.existsOrganizerConflict(organizer.getId(), startTime, endTime, meetingId)) {
            throw new ApiException(HttpStatus.CONFLICT, "Organizer already has another meeting in the requested time range.");
        }
        if (!participants.isEmpty()) {
            Map<Long, String> emailsById = participants.stream().collect(java.util.stream.Collectors.toMap(User::getId, User::getEmail));
            List<Long> conflicts = meetingRepository.findConflictingParticipantIds(emailsById.keySet(), startTime, endTime, meetingId);
            if (!conflicts.isEmpty()) {
                String emails = conflicts.stream().map(emailsById::get).sorted().distinct()
                        .collect(java.util.stream.Collectors.joining(", "));
                throw new ApiException(HttpStatus.CONFLICT, "Participants already booked in the requested time range: " + emails);
            }
        }
    }

    private List<MeetingParticipant> buildParticipants(Meeting meeting, List<User> participants) {
        List<MeetingParticipant> result = new ArrayList<>();
        for (User user : participants) {
            MeetingParticipant participant = new MeetingParticipant();
            participant.setMeeting(meeting);
            participant.setUser(user);
            participant.setAttendanceStatus(AttendanceStatus.PENDING);
            result.add(participant);
        }
        return result;
    }

    private void ensureVisible(AuthenticatedUser currentUser, Meeting meeting) {
        boolean organizer = meeting.getOrganizer().getId().equals(currentUser.id());
        boolean participant = meeting.getParticipants().stream().anyMatch(item -> item.getUser().getId().equals(currentUser.id()));
        if (!organizer && !participant && currentUser.role() != UserRole.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot access this meeting.");
        }
    }

    private void ensureOwnerOrAdmin(AuthenticatedUser currentUser, Meeting meeting) {
        if (!meeting.getOrganizer().getId().equals(currentUser.id()) && currentUser.role() != UserRole.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the organizer or an admin can modify this meeting.");
        }
    }

    private MeetingResponse toResponse(Meeting meeting) {
        return new MeetingResponse(
                meeting.getId(),
                meeting.getTitle(),
                meeting.getDescription(),
                meeting.getStatus().name(),
                meeting.getStartTime(),
                meeting.getEndTime(),
                new UserSummary(
                        meeting.getOrganizer().getId(),
                        meeting.getOrganizer().getEmail(),
                        meeting.getOrganizer().getFullName()
                ),
                roomService.toResponse(meeting.getRoom()),
                meeting.getParticipants().stream()
                        .map(participant -> new ParticipantResponse(
                                participant.getUser().getId(),
                                participant.getUser().getEmail(),
                                participant.getUser().getFullName(),
                                participant.getAttendanceStatus().name()
                        ))
                        .sorted(java.util.Comparator.comparing(ParticipantResponse::email))
                        .toList()
        );
    }
}
