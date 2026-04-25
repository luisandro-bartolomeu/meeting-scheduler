package com.luisandro.MeetingScheduler.Repositories;

import com.luisandro.MeetingScheduler.Models.User;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findByIdIn(Collection<Long> ids);
}
