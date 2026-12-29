package com.home.media;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;

import static org.mockito.Mockito.mockStatic;

class MediaApplicationTest {
    private String[] arguments;
    private MockedStatic<SpringApplication> application;

    @BeforeEach
    void setUp() throws Exception {
        arguments = new String[]{"--server.port=0"};
        application = mockStatic(SpringApplication.class);
    }

    @Test
    void delegatesStartupWithoutStartingSpring() {
        MediaApplication.main(arguments);
        application.verify(() -> SpringApplication.run(MediaApplication.class, arguments));
    }

    @AfterEach
    void tearDown() throws Exception {
        application.close();
    }
}