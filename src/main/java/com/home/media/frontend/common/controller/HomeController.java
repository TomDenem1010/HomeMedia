package com.home.media.frontend.common.controller;

import com.home.media.common.logging.LogDebug;
import com.home.media.common.logging.LogInfo;

import com.home.media.frontend.common.model.Navigation;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.servlet.ModelAndView;

@Controller
@LogDebug
@LogInfo
public class HomeController {

    @GetMapping("/")
    public ModelAndView home(@ModelAttribute("navigation") Navigation navigation) {
        if (navigation.authAllowed()) {
            return new ModelAndView("redirect:/auth");
        }
        if (navigation.differenceAllowed()) {
            return new ModelAndView("redirect:/difference");
        }
        if (navigation.videoAllowed()) {
            return new ModelAndView("redirect:/video");
        }
        return new ModelAndView("home");
    }
}
