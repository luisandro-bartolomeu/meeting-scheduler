package com.luisandro.MeetingScheduler.Controller;

import com.luisandro.MeetingScheduler.Service.AuthService;
import com.luisandro.MeetingScheduler.annotation.RateLimit;
import com.luisandro.MeetingScheduler.auth.AuthenticatedUser;
import com.luisandro.MeetingScheduler.dto.AuthRequests.LoginRequest;
import com.luisandro.MeetingScheduler.dto.AuthRequests.RegisterRequest;
import com.luisandro.MeetingScheduler.dto.AuthResponses.TokenResponse;
import com.luisandro.MeetingScheduler.dto.AuthResponses.UserProfileResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @RateLimit
    @Operation(summary = "Register a new user")
    public TokenResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    @RateLimit
    @Operation(summary = "Login with email and password")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    @Operation(summary = "Return the current authenticated user")
    public UserProfileResponse me(@AuthenticationPrincipal AuthenticatedUser user) {
        return authService.me(user);
    }
}
