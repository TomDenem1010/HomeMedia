package com.home.media.frontend.auth.controller;

import com.home.media.common.logging.LogDebug;
import com.home.media.common.logging.LogInfo;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.ModelAndView;

@Controller
@LogDebug
@LogInfo
public class LoginController {

    @GetMapping("/login")
    public ModelAndView login() {
        return new ModelAndView("auth/login");
    }

}
