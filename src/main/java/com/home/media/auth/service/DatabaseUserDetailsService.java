package com.home.media.auth.service;

import com.home.media.auth.repository.UserRepository;
import com.home.media.auth.security.UserPrincipal;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        var user = userRepository.findByUsername(username.toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new UsernameNotFoundException("Invalid username or password."));
        var authorities = user.getAuthorities().stream()
                .map(authority -> new SimpleGrantedAuthority(authority.name())).toList();
        return new UserPrincipal(user.getId(), user.getUsername(), user.getPasswordHash(), authorities);
    }
}
