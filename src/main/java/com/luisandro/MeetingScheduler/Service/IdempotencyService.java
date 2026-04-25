package com.luisandro.MeetingScheduler.Service;

import com.luisandro.MeetingScheduler.Models.IdempotencyRecord;
import com.luisandro.MeetingScheduler.Repositories.IdempotencyRecordRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private final IdempotencyRecordRepository repository;

    public Optional<IdempotencyRecord> find(String actor, String key, String method, String path) {
        return repository.findByActorAndIdempotencyKeyAndHttpMethodAndRequestPath(actor, key, method, path);
    }

    public void save(IdempotencyRecord record) {
        repository.save(record);
    }
}
