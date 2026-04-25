package com.luisandro.MeetingScheduler.Repositories;

import com.luisandro.MeetingScheduler.Models.Meeting;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MeetingRepository extends JpaRepository<Meeting, Long> {

    @Query("""
            select distinct m
            from Meeting m
            left join fetch m.organizer
            left join fetch m.room
            left join fetch m.participants participant
            left join fetch participant.user
            where m.id = :meetingId
            """)
    Optional<Meeting> findDetailedById(@Param("meetingId") Long meetingId);

    @Query("""
            select distinct m
            from Meeting m
            left join fetch m.organizer
            left join fetch m.room
            left join fetch m.participants participant
            left join fetch participant.user
            where (
                lower(m.organizer.email) = lower(:email)
                or lower(participant.user.email) = lower(:email)
            )
              and (:from is null or m.endTime >= :from)
              and (:to is null or m.startTime <= :to)
            order by m.startTime asc
            """)
    List<Meeting> findVisibleForUser(
            @Param("email") String email,
            @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to
    );

    @Query("""
            select (count(m) > 0)
            from Meeting m
            where m.room.id = :roomId
              and m.status = com.luisandro.MeetingScheduler.Models.MeetingStatus.SCHEDULED
              and (:meetingId is null or m.id <> :meetingId)
              and m.startTime < :endTime
              and m.endTime > :startTime
            """)
    boolean existsRoomConflict(
            @Param("roomId") Long roomId,
            @Param("startTime") OffsetDateTime startTime,
            @Param("endTime") OffsetDateTime endTime,
            @Param("meetingId") Long meetingId
    );

    @Query("""
            select (count(m) > 0)
            from Meeting m
            where m.organizer.id = :organizerId
              and m.status = com.luisandro.MeetingScheduler.Models.MeetingStatus.SCHEDULED
              and (:meetingId is null or m.id <> :meetingId)
              and m.startTime < :endTime
              and m.endTime > :startTime
            """)
    boolean existsOrganizerConflict(
            @Param("organizerId") Long organizerId,
            @Param("startTime") OffsetDateTime startTime,
            @Param("endTime") OffsetDateTime endTime,
            @Param("meetingId") Long meetingId
    );

    @Query("""
            select distinct participant.user.id
            from Meeting m
            join m.participants participant
            where participant.user.id in :userIds
              and m.status = com.luisandro.MeetingScheduler.Models.MeetingStatus.SCHEDULED
              and (:meetingId is null or m.id <> :meetingId)
              and m.startTime < :endTime
              and m.endTime > :startTime
            """)
    List<Long> findConflictingParticipantIds(
            @Param("userIds") Collection<Long> userIds,
            @Param("startTime") OffsetDateTime startTime,
            @Param("endTime") OffsetDateTime endTime,
            @Param("meetingId") Long meetingId
    );
}
