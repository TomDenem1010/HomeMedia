package com.home.media.frontend.auth.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LoginControllerTest {
    private LoginController controller;

    @BeforeEach
    void setUp() throws Exception {
        controller = new LoginController();
    }

    @Test
    void selectsLoginTemplate() {
        assertEquals("auth/login", controller.login().getViewName());
    }
}