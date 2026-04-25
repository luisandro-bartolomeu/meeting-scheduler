package com.luisandro.MeetingScheduler.Service;

import com.luisandro.MeetingScheduler.Models.AuthToken;
import com.luisandro.MeetingScheduler.Models.User;
import com.luisandro.MeetingScheduler.Repositories.AuthTokenRepository;
import com.luisandro.MeetingScheduler.auth.AuthenticatedUser;
import com.luisandro.MeetingScheduler.auth.IssuedToken;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TokenService {

    private final AuthTokenRepository authTokenRepository;

    @Transactional
    public IssuedToken issue(User user, OffsetDateTime expiresAt) {
        byte[] random = new byte[48];
        ThreadLocalRandom.current().nextBytes(random);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(random);

        AuthToken token = new AuthToken();
        token.setUser(user);
        token.setTokenHash(hash(rawToken));
        token.setExpiresAt(expiresAt);
        token.setRevoked(false);
        authTokenRepository.save(token);

        return new IssuedToken(rawToken, expiresAt);
    }

    @Transactional
    public Optional<AuthenticatedUser> authenticate(String rawToken) {
        return authTokenRepository.findByTokenHashAndRevokedFalseAndExpiresAtAfter(hash(rawToken), OffsetDateTime.now())
                .map(token -> {
                    token.setLastUsedAt(OffsetDateTime.now());
                    User user = token.getUser();
                    return new AuthenticatedUser(user.getId(), user.getEmail(), user.getFullName(), user.getRole());
                });
    }

    private String hash(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }
}
