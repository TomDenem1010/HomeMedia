package com.home.media.frontend.difference.model;

import com.home.media.difference.dto.ComparisonRequest;
import com.home.media.difference.dto.ComparisonResponse;
import com.home.media.frontend.common.model.FormError;
import java.util.List;

public record ComparisonPage(ComparisonRequest request, ComparisonResponse result,
                             List<FormError> errors, List<String> pathSuggestions) {

    public ComparisonPage {
        errors = List.copyOf(errors);
        pathSuggestions = List.copyOf(pathSuggestions);
    }
}
