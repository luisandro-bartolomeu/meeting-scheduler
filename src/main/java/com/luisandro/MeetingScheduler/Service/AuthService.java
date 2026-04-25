package com.luisandro.MeetingScheduler.Service;

import com.luisandro.MeetingScheduler.Models.User;
import com.luisandro.MeetingScheduler.Models.UserRole;
import com.luisandro.MeetingScheduler.Repositories.UserRepository;
import com.luisandro.MeetingScheduler.auth.AuthenticatedUser;
import com.luisandro.MeetingScheduler.auth.IssuedToken;
import com.luisandro.MeetingScheduler.config.SecurityProperties;
import com.luisandro.MeetingScheduler.dto.AuthRequests.LoginRequest;
import com.luisandro.MeetingScheduler.dto.AuthRequests.RegisterRequest;
import com.luisandro.MeetingScheduler.dto.AuthResponses.TokenResponse;
import com.luisandro.MeetingScheduler.dto.AuthResponses.UserProfileResponse;
import com.luisandro.MeetingScheduler.exception.ApiException;
import java.time.OffsetDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final SecurityProperties securityProperties;

    @Transactional
    public TokenResponse register(RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered.");
        }
        User user = new User();
        user.setEmail(request.email().toLowerCase());
        user.setFullName(request.fullName());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(UserRole.USER);
        userRepository.save(user);
        return toTokenResponse(user, tokenService.issue(user, OffsetDateTime.now().plus(securityProperties.tokenTtl())));
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials."));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials.");
        }
        return toTokenResponse(user, tokenService.issue(user, OffsetDateTime.now().plus(securityProperties.tokenTtl())));
    }

    public UserProfileResponse me(AuthenticatedUser user) {
        return new UserProfileResponse(user.id(), user.email(), user.fullName(), user.role().name());
    }

    private TokenResponse toTokenResponse(User user, IssuedToken token) {
        return new TokenResponse(
                token.token(),
                "Bearer",
                token.expiresAt(),
                new UserProfileResponse(user.getId(), user.getEmail(), user.getFullName(), user.getRole().name())
        );
    }
}
