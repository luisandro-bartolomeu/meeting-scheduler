package com.luisandro.MeetingScheduler.Service;

import com.luisandro.MeetingScheduler.Models.Room;
import com.luisandro.MeetingScheduler.Repositories.RoomRepository;
import com.luisandro.MeetingScheduler.dto.RoomDtos.RoomRequest;
import com.luisandro.MeetingScheduler.dto.RoomDtos.RoomResponse;
import com.luisandro.MeetingScheduler.exception.ApiException;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RoomService {

    private final RoomRepository roomRepository;

    @Transactional(readOnly = true)
    public List<RoomResponse> listAll() {
        return roomRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RoomResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    @Transactional
    public RoomResponse create(RoomRequest request) {
        if (roomRepository.existsByNameIgnoreCase(request.name())) {
            throw new ApiException(HttpStatus.CONFLICT, "Room name is already in use.");
        }
        Room room = new Room();
        room.setName(request.name());
        room.setLocation(request.location());
        room.setCapacity(request.capacity());
        room.setResources(request.resources());
        roomRepository.save(room);
        return toResponse(room);
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> getAvailableRoomsNow() {
        return roomRepository.findAvailableRooms(OffsetDateTime.now()).stream().map(this::toResponse).toList();
    }

    public Room findEntity(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Room not found."));
    }

    public RoomResponse toResponse(Room room) {
        return new RoomResponse(room.getId(), room.getName(), room.getLocation(), room.getCapacity(), room.getResources());
    }
}
