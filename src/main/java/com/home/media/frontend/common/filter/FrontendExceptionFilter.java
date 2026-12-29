package com.home.media.frontend.common.filter;

import com.home.media.common.exception.InternalMediaException;
import com.home.media.common.exception.MediaException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.ServletException;
import org.springframework.core.annotation.Order;
import org.springframework.core.Ordered;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class FrontendExceptionFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) {
        try {
            chain.doFilter(request, response);
        } catch (Throwable exception) {
            Throwable failure = exception;
            while (failure instanceof ServletException && failure.getCause() != null) {
                failure = failure.getCause();
            }
            if (failure instanceof MediaException mediaException) {
                throw mediaException;
            }
            if (failure instanceof AuthenticationException authenticationException) {
                throw authenticationException;
            }
            if (failure instanceof AccessDeniedException accessDeniedException) {
                throw accessDeniedException;
            }
            throw new InternalMediaException(exception);
        }
    }
}
