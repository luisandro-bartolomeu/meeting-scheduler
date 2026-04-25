package com.luisandro.MeetingScheduler.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.luisandro.MeetingScheduler.annotation.Idempotent;
import com.luisandro.MeetingScheduler.auth.AuthenticatedUser;
import com.luisandro.MeetingScheduler.Models.IdempotencyRecord;
import com.luisandro.MeetingScheduler.Service.IdempotencyService;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
@Component
@RequiredArgsConstructor
public class IdempotencyAspect {

    private final IdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;

    @Around("@annotation(idempotent)")
    public Object applyIdempotency(ProceedingJoinPoint joinPoint, Idempotent idempotent) throws Throwable {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
        HttpServletRequest request = attributes.getRequest();

        String key = request.getHeader("Idempotency-Key");
        if (key == null || key.isBlank()) {
            return joinPoint.proceed();
        }

        String actor = resolveActor();
        String requestHash = hash(objectMapper.writeValueAsString(joinPoint.getArgs()));
        var existing = idempotencyService.find(actor, key, request.getMethod(), request.getRequestURI());
        if (existing.isPresent()) {
            IdempotencyRecord record = existing.get();
            if (!record.getRequestHash().equals(requestHash)) {
                throw new com.luisandro.MeetingScheduler.exception.ApiException(
                        org.springframework.http.HttpStatus.CONFLICT,
                        "Idempotency key already used with a different payload."
                );
            }
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            Object body = objectMapper.readValue(record.getResponseBody(), signature.getMethod().getReturnType());
            return body;
        }

        Object result = joinPoint.proceed();
        if (result != null) {
            IdempotencyRecord record = new IdempotencyRecord();
            record.setActor(actor);
            record.setIdempotencyKey(key);
            record.setHttpMethod(request.getMethod());
            record.setRequestPath(request.getRequestURI());
            record.setRequestHash(requestHash);
            record.setResponseStatus(resolveStatus(result));
            record.setResponseBody(objectMapper.writeValueAsString(result));
            record.setContentType("application/json");
            idempotencyService.save(record);
        }
        return result;
    }

    private int resolveStatus(Object result) {
        if (result instanceof ResponseEntity<?> responseEntity) {
            return responseEntity.getStatusCode().value();
        }
        return 200;
    }

    private String resolveActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
            return user.email();
        }
        return "anonymous";
    }

    private String hash(String input) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        return HexFormat.of().formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
    }
}
