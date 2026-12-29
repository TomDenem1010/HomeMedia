package com.home.media.auth.security;

import com.home.media.common.exception.InvalidMediaArgumentException;
import java.io.Serial;
import java.util.Collection;
import java.util.List;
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
        if (userId == null || userId <= 0) {
            throw new InvalidMediaArgumentException("The user ID must be positive.");
        }
        if (username == null || password == null || authorities == null) {
            throw new InvalidMediaArgumentException("User credentials and authorities are required.");
        }
        this.userId = userId;
        this.username = username;
        this.password = password;
        this.authorities = List.copyOf(authorities);
    }

    @Override
    public void eraseCredentials() {
        password = null;
    }
}
