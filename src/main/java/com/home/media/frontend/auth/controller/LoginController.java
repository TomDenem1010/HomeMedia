package com.home.media.frontend.auth.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.ModelAndView;

@Controller
public class LoginController {

    @GetMapping("/login")
    public ModelAndView login() {
        return new ModelAndView("auth/login");
    }

    @GetMapping("/")
    public ModelAndView home() {
        return new ModelAndView("redirect:/auth");
    }
}
