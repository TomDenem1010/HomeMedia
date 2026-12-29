package com.home.media.auth.security;

import com.home.media.auth.model.Authority;
import com.home.media.auth.repository.UserRepository;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

@RequiredArgsConstructor
public final class AuthorityAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {

    private final UserRepository userRepository;
    private final Authority authority;

    @Override
    public AuthorizationDecision authorize(Supplier<? extends Authentication> authentication,
                                           RequestAuthorizationContext context) {
        var current = authentication.get();
        if (current == null || !current.isAuthenticated()
                || current instanceof AnonymousAuthenticationToken
                || !(current.getPrincipal() instanceof UserPrincipal principal)) {
            return new AuthorizationDecision(false);
        }
        return new AuthorizationDecision(userRepository.hasAuthority(principal.getUserId(), authority));
    }
}
