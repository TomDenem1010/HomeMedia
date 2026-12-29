package com.home.media;

import java.util.Properties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mockStatic;

class MediaApplicationTest {
    private String[] arguments;
    private Properties properties;
    private MockedStatic<SpringApplication> application;

    @BeforeEach
    void setUp() throws Exception {
        arguments = new String[]{"--server.port=0"};
        application = mockStatic(SpringApplication.class);
        properties = new Properties();
        try (var resource = MediaApplication.class.getResourceAsStream("/application.properties")) {
            assertNotNull(resource);
            properties.load(resource);
        }
    }

    @Test
    void delegatesStartupWithoutStartingSpring() {
        MediaApplication.main(arguments);
        application.verify(() -> SpringApplication.run(MediaApplication.class, arguments));
    }

    @Test
    void bindsWebServerToLoopbackByDefault() {
        assertEquals("127.0.0.1", properties.getProperty("server.address"));
    }
    @AfterEach
    void tearDown() throws Exception {
        application.close();
    }
}