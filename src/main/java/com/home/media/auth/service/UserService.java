package com.home.media.auth.service;

import com.home.media.auth.dto.CreateUserRequest;
import com.home.media.auth.dto.UpdateUserRequest;
import com.home.media.auth.dto.UserResponse;
import com.home.media.auth.dto.UserLookup;
import com.home.media.auth.dto.UserAccessRequest;
import com.home.media.auth.dto.UserAccessResponse;
import com.home.media.auth.entity.User;
import com.home.media.auth.exception.UserManagementException;
import com.home.media.auth.exception.UserNotFoundException;
import com.home.media.auth.model.Authority;
import com.home.media.auth.repository.UserRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Validated
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public List<UserResponse> listUsers() {
        return userRepository.findAllByOrderByUsernameAsc().stream().map(this::toResponse).toList();
    }

    public List<Authority> listAuthorities() {
        return List.of(Authority.values());
    }

    public UserAccessResponse getAccess(@Valid UserAccessRequest request) {
        var authorities = userRepository.findByUsername(normalizeUsername(request.username()))
                .map(User::getAuthorities).orElse(Set.of());
        return new UserAccessResponse(authorities);
    }

    public UserResponse getUser(@Valid UserLookup request) {
        return toResponse(userRepository.findById(request.id()).orElseThrow(UserNotFoundException::new));
    }

    @Transactional
    public UserResponse createUser(@Valid CreateUserRequest request) {
        String username = normalizeUsername(request.username());
        if (userRepository.existsByUsername(username)) {
            throw duplicateUsername();
        }
        User user = new User(username, passwordEncoder.encode(request.password()), request.authorities());
        save(user);
        return toResponse(user);
    }

    @Transactional
    public UserResponse updateUser(@Valid UpdateUserRequest request) {
        List<User> users = userRepository.findAllForUpdate();
        User user = users.stream().filter(candidate -> candidate.getId().equals(request.id()))
                .findFirst().orElseThrow(UserNotFoundException::new);
        if (user.getVersion() != request.version()) {
            throw new UserManagementException(null, "This user was changed by another request. Reload the page and try again.");
        }
        String username = normalizeUsername(request.username());
        if (userRepository.existsByUsernameAndIdNot(username, user.getId())) {
            throw duplicateUsername();
        }
        boolean removesAuth = user.getAuthorities().contains(Authority.AUTH)
                && !request.authorities().contains(Authority.AUTH);
        if (removesAuth && users.stream().filter(candidate -> candidate.getAuthorities().contains(Authority.AUTH)).count() == 1) {
            throw new UserManagementException("authorities", "The last AUTH permission cannot be removed.");
        }
        String passwordHash = request.password() == null || request.password().isEmpty()
                ? null : passwordEncoder.encode(request.password());
        user.update(username, passwordHash, request.authorities());
        // Collection-only changes must also advance the optimistic version.
        save(user);
        return toResponse(user);
    }

    private void save(User user) {
        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            throw duplicateUsername();
        }
    }

    private UserManagementException duplicateUsername() {
        return new UserManagementException("username", "This username is already in use.");
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getAuthorities(), user.getVersion());
    }

    private String normalizeUsername(String username) {
        return username.toLowerCase(Locale.ROOT);
    }
}
