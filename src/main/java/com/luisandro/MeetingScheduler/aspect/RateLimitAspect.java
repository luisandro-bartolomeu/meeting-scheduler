package com.luisandro.MeetingScheduler.aspect;

import com.luisandro.MeetingScheduler.annotation.RateLimit;
import com.luisandro.MeetingScheduler.config.RateLimitProperties;
import com.luisandro.MeetingScheduler.exception.ApiException;
import com.luisandro.MeetingScheduler.Service.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
@Component
@RequiredArgsConstructor
public class RateLimitAspect {

    private final RateLimitService rateLimitService;
    private final RateLimitProperties properties;

    @Before("@annotation(rateLimit)")
    public void applyRateLimit(RateLimit rateLimit) {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
        HttpServletRequest request = attributes.getRequest();
        boolean authPath = request.getRequestURI().startsWith("/api/auth");
        String key = authPath
                ? "auth:" + request.getRemoteAddr()
                : request.getRequestURI() + ":" + request.getRemoteAddr();
        int capacity = authPath ? properties.authCapacity() : rateLimit.requests();
        long seconds = authPath ? properties.authWindow().toSeconds() : rateLimit.seconds();
        boolean allowed = rateLimitService.tryConsume(
                key,
                capacity > 0 ? capacity : properties.defaultCapacity(),
                java.time.Duration.ofSeconds(seconds > 0 ? seconds : properties.defaultWindow().toSeconds())
        );
        if (!allowed) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Rate limit exceeded. Retry later.");
        }
    }
}
