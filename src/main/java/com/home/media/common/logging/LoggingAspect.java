package com.home.media.common.logging;

import com.home.media.auth.security.UserPrincipal;
import java.util.Arrays;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import lombok.extern.slf4j.Slf4j;

@Aspect
@Component
@Slf4j
public class LoggingAspect {

    @Around("execution(public * *(..)) && (@within(com.home.media.common.logging.LogDebug)"
            + " || @annotation(com.home.media.common.logging.LogDebug))")
    public Object logDebug(ProceedingJoinPoint joinPoint) throws Throwable {
        var caller = currentCaller();
        String method = joinPoint.getSignature().toShortString();
        log.debug("{} userId={} username={} input={}", method, caller.id(), caller.username(),
                Arrays.deepToString(joinPoint.getArgs()));
        Object result = joinPoint.proceed();
        log.debug("{} userId={} username={} output={}", method, caller.id(), caller.username(), result);
        return result;
    }

    @Around("execution(public * *(..)) && (@within(com.home.media.common.logging.LogInfo)"
            + " || @annotation(com.home.media.common.logging.LogInfo))")
    public Object logInfo(ProceedingJoinPoint joinPoint) throws Throwable {
        var caller = currentCaller();
        long start = System.nanoTime();
        try {
            return joinPoint.proceed();
        } finally {
            log.info("{} userId={} username={} executionTimeMs={}",
                    joinPoint.getSignature().toShortString(),
                    caller.id(), caller.username(),
                    (System.nanoTime() - start) / 1_000_000.0);
        }
    }

    private Caller currentCaller() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return new Caller(null, "anonymous");
        }
        if (authentication.getPrincipal() instanceof UserPrincipal principal) {
            return new Caller(principal.getUserId(), principal.getUsername());
        }
        return new Caller(null, authentication.getName());
    }

    private record Caller(Long id, String username) {
    }
}
