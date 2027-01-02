package com.home.media.frontend.difference.controller;

import com.home.media.common.logging.LogDebug;
import com.home.media.common.logging.LogInfo;

import com.home.media.difference.controller.DifferenceController;
import com.home.media.difference.dto.ComparisonRequest;
import com.home.media.difference.dto.ComparisonResponse;
import com.home.media.difference.exception.ComparisonException;
import com.home.media.difference.exception.ComparisonTimeoutException;
import com.home.media.frontend.common.model.FormError;
import com.home.media.frontend.difference.model.ComparisonPage;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;

@Controller
@RequestMapping("/difference")
@RequiredArgsConstructor
@LogDebug
@LogInfo
public class DifferencePageController {

    private final DifferenceController differenceController;

    @GetMapping
    public ModelAndView comparison() {
        return page(new ComparisonRequest("", ""), null, List.of());
    }

    @PostMapping
    public ModelAndView compare(@Valid @ModelAttribute ComparisonRequest request, BindingResult binding) {
        List<FormError> errors = new ArrayList<>(binding.getFieldErrors().stream()
                .map(error -> new FormError(error.getField(), error.getDefaultMessage())).toList());
        if (errors.isEmpty()) {
            try {
                return page(request, differenceController.compare(request), List.of());
            } catch (ComparisonException exception) {
                errors.add(new FormError(exception.getField(), exception.getMessage()));
            } catch (ComparisonTimeoutException exception) {
                errors.add(new FormError(null, exception.getMessage()));
            }
        }
        return page(request, null, errors);
    }

    private ModelAndView page(ComparisonRequest request, ComparisonResponse result, List<FormError> errors) {
        var page = new ComparisonPage(request, result, errors, differenceController.pathSuggestions().paths());
        return new ModelAndView("difference/comparison", "page", page);
    }
}
