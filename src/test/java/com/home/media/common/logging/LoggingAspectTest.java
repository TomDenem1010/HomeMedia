package com.home.media.common.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.home.media.auth.security.UserPrincipal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.*;

class LoggingAspectTest {

    @Test
    void includesCallerInEveryLogAndHandlesAnonymousCalls() {
        var logger = (Logger) LoggerFactory.getLogger(LoggingAspect.class);
        var previousLevel = logger.getLevel();
        var previousContext = SecurityContextHolder.getContext();
        var events = new ListAppender<ILoggingEvent>();
        events.start();
        logger.addAppender(events);
        logger.setLevel(Level.DEBUG);
        SecurityContextHolder.setContext(SecurityContextHolder.createEmptyContext());
        try {
            var principal = new UserPrincipal(42L, "tester", "secret-password", List.of());
            var authenticated = UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of());
            var anonymous = new AnonymousAuthenticationToken("key", "anonymousUser",
                    List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS")));
            var factory = new AspectJProxyFactory(new SampleController());
            factory.addAspect(new LoggingAspect());
            SampleController proxy = factory.getProxy();

            for (int scenario = 0; scenario < 3; scenario++) {
                events.list.clear();
                SecurityContextHolder.getContext().setAuthentication(switch (scenario) {
                    case 0 -> authenticated;
                    case 1 -> anonymous;
                    default -> null;
                });
                String expected = scenario == 0 ? "userId=42 username=tester" : "userId=null username=anonymous";
                assertEquals("hello world", proxy.greet("world"));
                assertEquals(3, events.list.size());
                assertTrue(events.list.stream().allMatch(event -> event.getFormattedMessage().contains(expected)));
                assertThrows(IllegalStateException.class, proxy::fail);
                assertEquals(5, events.list.size());
                assertTrue(events.list.stream().allMatch(event -> event.getFormattedMessage().contains(expected)));
                assertTrue(events.list.stream().noneMatch(event -> event.getFormattedMessage().contains("secret-password")));
            }
        } finally {
            SecurityContextHolder.setContext(previousContext);
            logger.detachAppender(events);
            logger.setLevel(previousLevel);
            events.stop();
        }
    }

    @Test
    void respectsLoggingLevelWithoutChangingTheResult() {
        var logger = (Logger) LoggerFactory.getLogger(LoggingAspect.class);
        var previousLevel = logger.getLevel();
        var events = new ListAppender<ILoggingEvent>();
        events.start();
        logger.addAppender(events);
        logger.setLevel(Level.DEBUG);
        try {
            for (var level : new Level[]{Level.DEBUG, Level.INFO, Level.WARN, Level.OFF}) {
                events.list.clear();
                logger.setLevel(level);
                var factory = new AspectJProxyFactory(new SampleController());
                factory.addAspect(new LoggingAspect());
                SampleController proxy = factory.getProxy();
                assertEquals("hello world", proxy.greet("world"));
                long expectedDebug = level == Level.DEBUG ? 2 : 0;
                long expectedInfo = level == Level.DEBUG || level == Level.INFO ? 1 : 0;
                assertEquals(expectedDebug, events.list.stream()
                        .filter(event -> event.getLevel() == Level.DEBUG).count(), level.toString());
                assertEquals(expectedInfo, events.list.stream()
                        .filter(event -> event.getLevel() == Level.INFO).count(), level.toString());
            }
        } finally {
            logger.detachAppender(events);
            logger.setLevel(previousLevel);
            events.stop();
        }
    }

    @Test
    void logsArgumentsResultAndDurationThroughSpringProxy() {
        var logger = (Logger) LoggerFactory.getLogger(LoggingAspect.class);
        var previousLevel = logger.getLevel();
        var events = new ListAppender<ILoggingEvent>();
        events.start();
        logger.addAppender(events);
        logger.setLevel(Level.DEBUG);
        try {
            var target = new SampleController();
            var factory = new AspectJProxyFactory(target);
            factory.addAspect(new LoggingAspect());
            SampleController proxy = factory.getProxy();
            assertEquals("hello world", proxy.greet("world"));
            assertTrue(events.list.stream().anyMatch(event -> event.getLevel() == Level.DEBUG
                    && event.getFormattedMessage().contains("input=[world]")));
            assertTrue(events.list.stream().anyMatch(event -> event.getLevel() == Level.DEBUG
                    && event.getFormattedMessage().contains("output=hello world")));
            assertEquals(1, events.list.stream().filter(event -> event.getLevel() == Level.INFO
                    && event.getFormattedMessage().contains("executionTimeMs=")).count());

            events.list.clear();
            assertSame(target.failure, assertThrows(IllegalStateException.class, proxy::fail));
            assertEquals(1, events.list.stream().filter(event -> event.getLevel() == Level.INFO
                    && event.getFormattedMessage().contains("executionTimeMs=")).count());
        } finally {
            logger.detachAppender(events);
            logger.setLevel(previousLevel);
            events.stop();
        }
    }

    @LogDebug
    @LogInfo
    public static class SampleController {
        final IllegalStateException failure = new IllegalStateException("test failure");

        @LogDebug
        @LogInfo
        public String greet(String name) {
            return "hello " + name;
        }

        public void fail() {
            throw failure;
        }
    }
}
