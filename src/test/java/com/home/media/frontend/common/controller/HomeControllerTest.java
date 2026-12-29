package com.home.media.frontend.common.controller;

import com.home.media.auth.model.Authority;
import com.home.media.frontend.common.model.Navigation;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HomeControllerTest {
    private HomeController controller;

    @BeforeEach
    void setUp() {
        controller = new HomeController();
    }

    @Test
    void prioritizesAuthThenDifferenceThenHome() {
        assertEquals("redirect:/auth", controller.home(new Navigation(Set.of(Authority.AUTH, Authority.DIFFERENCE), "")).getViewName());
        assertEquals("redirect:/difference", controller.home(new Navigation(Set.of(Authority.DIFFERENCE), "")).getViewName());
        assertEquals("home", controller.home(new Navigation(Set.of(), "")).getViewName());
    }
}