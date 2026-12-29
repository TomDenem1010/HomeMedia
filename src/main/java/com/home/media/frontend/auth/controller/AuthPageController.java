package com.home.media.frontend.auth.controller;

import com.home.media.common.logging.LogDebug;
import com.home.media.common.logging.LogInfo;

import com.home.media.auth.controller.UserController;
import com.home.media.auth.dto.CreateUserRequest;
import com.home.media.auth.dto.UpdateUserRequest;
import com.home.media.auth.dto.UserLookup;
import com.home.media.auth.exception.UserManagementException;
import com.home.media.auth.model.Authority;
import com.home.media.frontend.common.model.FormError;
import com.home.media.frontend.auth.model.UserFormPage;
import com.home.media.frontend.auth.model.UserListPage;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Controller
@RequestMapping("/auth")
@RequiredArgsConstructor
@LogDebug
@LogInfo
public class AuthPageController {

    private final UserController userController;

    @GetMapping
    public ModelAndView list() {
        return new ModelAndView("auth/users", "page", new UserListPage(userController.listUsers().users()));
    }

    @GetMapping("/users/new")
    public ModelAndView newUser() {
        return form(null, null, "", Set.of(), List.of());
    }

    @GetMapping("/users/{id}/edit")
    public ModelAndView editUser(@Valid @ModelAttribute UserLookup request) {
        var user = userController.getUser(request);
        return form(user.id(), user.version(), user.username(), user.authorities(), List.of());
    }

    @PostMapping("/users")
    public ModelAndView create(@Valid @ModelAttribute CreateUserRequest request, BindingResult binding) {
        List<FormError> errors = errors(binding);
        if (errors.isEmpty()) {
            try {
                userController.createUser(request);
                return new ModelAndView("redirect:/auth?created");
            } catch (UserManagementException exception) {
                errors.add(new FormError(exception.getField(), exception.getMessage()));
            }
        }
        return form(null, null, request.username(), request.authorities(), errors);
    }

    @PostMapping("/users/{id}")
    public ModelAndView update(@Valid @ModelAttribute UpdateUserRequest request, BindingResult binding) {
        List<FormError> errors = errors(binding);
        if (errors.isEmpty()) {
            try {
                userController.updateUser(request);
                return new ModelAndView("redirect:/auth?updated");
            } catch (UserManagementException exception) {
                errors.add(new FormError(exception.getField(), exception.getMessage()));
            }
        }
        return form(request.id(), request.version(), request.username(), request.authorities(), errors);
    }

    private ModelAndView form(Long id, Long version, String username, Set<Authority> authorities, List<FormError> errors) {
        var page = new UserFormPage(id, version, username, authorities, userController.listAuthorities().authorities(), errors);
        return new ModelAndView("auth/user-form", "page", page);
    }

    private List<FormError> errors(BindingResult binding) {
        return new ArrayList<>(binding.getFieldErrors().stream()
                .map(error -> new FormError(error.getField(), error.isBindingFailure()
                        ? "Invalid value for " + error.getField() + "." : error.getDefaultMessage()))
                .toList());
    }
}
