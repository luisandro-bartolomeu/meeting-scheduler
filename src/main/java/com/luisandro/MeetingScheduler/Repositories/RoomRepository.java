package com.luisandro.MeetingScheduler.Repositories;

import com.luisandro.MeetingScheduler.Models.Room;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoomRepository extends JpaRepository<Room, Long> {

    boolean existsByNameIgnoreCase(String name);

    Optional<Room> findByNameIgnoreCase(String name);

    @Query("""
            select r
            from Room r
            where not exists (
                select m
                from Meeting m
                where m.room.id = r.id
                  and m.status = com.luisandro.MeetingScheduler.Models.MeetingStatus.SCHEDULED
                  and :now between m.startTime and m.endTime
            )
            order by r.name
            """)
    List<Room> findAvailableRooms(@Param("now") OffsetDateTime now);
}
