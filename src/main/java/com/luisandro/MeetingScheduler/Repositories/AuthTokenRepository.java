package com.luisandro.MeetingScheduler.Repositories;

import com.luisandro.MeetingScheduler.Models.AuthToken;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthTokenRepository extends JpaRepository<AuthToken, Long> {

    @EntityGraph(attributePaths = "user")
    Optional<AuthToken> findByTokenHashAndRevokedFalseAndExpiresAtAfter(String tokenHash, OffsetDateTime now);
}
