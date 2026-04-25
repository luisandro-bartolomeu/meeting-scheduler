package com.luisandro.MeetingScheduler.Repositories;

import com.luisandro.MeetingScheduler.Models.IdempotencyRecord;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord, Long> {

    Optional<IdempotencyRecord> findByActorAndIdempotencyKeyAndHttpMethodAndRequestPath(
            String actor,
            String idempotencyKey,
            String httpMethod,
            String requestPath
    );
}
