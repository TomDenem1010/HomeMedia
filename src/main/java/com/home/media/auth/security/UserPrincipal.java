package com.home.media.auth.security;

import java.io.Serial;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(onlyExplicitlyIncluded = true)
public final class UserPrincipal implements UserDetails, CredentialsContainer {

    @Serial
    private static final long serialVersionUID = 1L;

    @EqualsAndHashCode.Include
    @ToString.Include
    private final Long userId;

    @ToString.Include
    private final String username;

    private String password;
    private final List<GrantedAuthority> authorities;

    public UserPrincipal(Long userId, String username, String password,
                         Collection<? extends GrantedAuthority> authorities) {
        this.userId = Objects.requireNonNull(userId);
        if (userId <= 0) {
            throw new IllegalArgumentException("The user ID must be positive.");
        }
        this.username = Objects.requireNonNull(username);
        this.password = Objects.requireNonNull(password);
        this.authorities = List.copyOf(authorities);
    }

    @Override
    public void eraseCredentials() {
        password = null;
    }
}
