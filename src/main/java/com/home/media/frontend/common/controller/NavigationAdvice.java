package com.home.media.frontend.common.controller;

import com.home.media.common.logging.LogDebug;
import com.home.media.common.logging.LogInfo;

import com.home.media.auth.controller.UserController;
import com.home.media.auth.dto.UserAccessRequest;
import com.home.media.auth.security.UserPrincipal;
import com.home.media.frontend.common.model.Navigation;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice(basePackages = "com.home.media.frontend")
@RequiredArgsConstructor
@LogDebug
@LogInfo
public class NavigationAdvice {

    private final UserController userController;

    @ModelAttribute("navigation")
    public Navigation navigation(Authentication authentication, HttpServletRequest request) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken
                || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            return new Navigation(Set.of(), "");
        }
        var access = userController.getAccess(new UserAccessRequest(principal.getUserId()));
        String path = request.getServletPath();
        String activeSection = path.startsWith("/difference") ? "DIFFERENCE"
                : path.startsWith("/auth") ? "AUTH"
                : path.startsWith("/video") ? "VIDEO" : "";
        return new Navigation(access.authorities(), activeSection);
    }
}
