package com.home.media.frontend.common.filter;

import com.home.media.common.exception.InternalMediaException;
import com.home.media.difference.exception.ComparisonException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.ServletException;
import java.io.IOException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class FrontendExceptionFilterTest {
    private FrontendExceptionFilter filter;
    private HttpServletRequest request;
    private HttpServletResponse response;
    private FilterChain chain;
    private ComparisonException knownFailure;

    @BeforeEach
    void setUp() {
        request = mock(HttpServletRequest.class);
        response = mock(HttpServletResponse.class);
        chain = mock(FilterChain.class);
        filter = new FrontendExceptionFilter();
        knownFailure = new ComparisonException("firstPath", "Unavailable", new IOException("Disconnected"));
    }

    @Test
    void continuesNormalRequests() throws Exception {
        filter.doFilterInternal(request, response, chain);
        verify(chain).doFilter(request, response);
    }

    @Test
    void preservesKnownMediaExceptionInstanceAndCause() throws Exception {
        doThrow(knownFailure).when(chain).doFilter(request, response);
        assertSame(knownFailure, assertThrows(ComparisonException.class,
                () -> filter.doFilterInternal(request, response, chain)));
    }

    @Test
    void doesNotWrapAnExistingInternalMediaExceptionAgain() throws Exception {
        var failure = new InternalMediaException(new IllegalStateException("Internal cause"));
        doThrow(failure).when(chain).doFilter(request, response);
        assertSame(failure, assertThrows(InternalMediaException.class,
                () -> filter.doFilterInternal(request, response, chain)));
    }

    @Test
    void unwrapsServletWrappersWithoutDiscardingTheOriginalMediaException() throws Exception {
        var wrapped = new ServletException("Outer wrapper", new ServletException("Inner wrapper", knownFailure));
        doThrow(wrapped).when(chain).doFilter(request, response);
        assertSame(knownFailure, assertThrows(ComparisonException.class,
                () -> filter.doFilterInternal(request, response, chain)));
    }

    @Test
    void wrapsUnexpectedRuntimeFailureAndPreservesItAsCause() throws Exception {
        var failure = new IllegalStateException("Private implementation details");
        doThrow(failure).when(chain).doFilter(request, response);
        var wrapped = assertThrows(InternalMediaException.class,
                () -> filter.doFilterInternal(request, response, chain));
        assertSame(failure, wrapped.getCause());
        assertEquals("An internal media error occurred.", wrapped.getMessage());
    }

    @Test
    void wrapsUnexpectedServletFailureWithItsFullCauseChain() throws Exception {
        var failure = new ServletException("Request failed", new IllegalArgumentException("Unexpected"));
        doThrow(failure).when(chain).doFilter(request, response);
        assertSame(failure, assertThrows(InternalMediaException.class,
                () -> filter.doFilterInternal(request, response, chain)).getCause());
    }

    @Test
    void wrapsUnexpectedIoFailure() throws Exception {
        var failure = new IOException("Response failed");
        doThrow(failure).when(chain).doFilter(request, response);
        assertSame(failure, assertThrows(InternalMediaException.class,
                () -> filter.doFilterInternal(request, response, chain)).getCause());
    }

    @Test
    void keepsAlreadyHandledHttpResponsesUnchanged() throws Exception {
        doAnswer(invocation -> { response.setStatus(404); return null; }).when(chain).doFilter(request, response);
        filter.doFilterInternal(request, response, chain);
        verify(response).setStatus(404);
    }

    @Test
    void wrapsJvmErrorsAsInternalMediaExceptions() throws Exception {
        var failure = new AssertionError("Fatal failure");
        doThrow(failure).when(chain).doFilter(request, response);
        assertSame(failure, assertThrows(InternalMediaException.class,
                () -> filter.doFilterInternal(request, response, chain)).getCause());
    }

    @Test
    void preservesRequiredUsernameNotFoundException() throws Exception {
        var failure = new UsernameNotFoundException("Invalid username or password.");
        doThrow(failure).when(chain).doFilter(request, response);
        assertSame(failure, assertThrows(UsernameNotFoundException.class,
                () -> filter.doFilterInternal(request, response, chain)));
    }

    @Test
    void preservesAuthenticationFailureInsideServletWrappers() throws Exception {
        var failure = new BadCredentialsException("Invalid credentials");
        var wrapped = new ServletException("Outer wrapper", new ServletException("Inner wrapper", failure));
        doThrow(wrapped).when(chain).doFilter(request, response);
        assertSame(failure, assertThrows(BadCredentialsException.class,
                () -> filter.doFilterInternal(request, response, chain)));
    }

    @Test
    void preservesAccessDeniedExceptionForSpringSecurity() throws Exception {
        var failure = new AccessDeniedException("Access denied");
        doThrow(failure).when(chain).doFilter(request, response);
        assertSame(failure, assertThrows(AccessDeniedException.class,
                () -> filter.doFilterInternal(request, response, chain)));
    }

    @Test
    void preservesAccessDeniedInsideServletWrapper() throws Exception {
        var failure = new AccessDeniedException("Access denied");
        doThrow(new ServletException("Request failed", failure)).when(chain).doFilter(request, response);
        assertSame(failure, assertThrows(AccessDeniedException.class,
                () -> filter.doFilterInternal(request, response, chain)));
    }
}
