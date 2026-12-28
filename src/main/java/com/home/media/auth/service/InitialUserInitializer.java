package com.home.media.auth.service;

import com.home.media.auth.config.BootstrapProperties;
import com.home.media.auth.dto.CreateUserRequest;
import com.home.media.auth.model.Authority;
import com.home.media.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class InitialUserInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final UserService userService;
    private final BootstrapProperties properties;

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        if (userRepository.count() == 0) {
            userService.createUser(new CreateUserRequest(properties.username(), properties.password(), Set.of(Authority.AUTH)));
        }
    }
}
