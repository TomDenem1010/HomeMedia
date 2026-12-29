package com.home.media.difference.service;

import com.home.media.difference.dto.ComparisonRequest;
import com.home.media.difference.dto.PathSuggestionsResponse;
import com.home.media.difference.entity.PathSuggestion;
import com.home.media.difference.repository.PathSuggestionRepository;
import jakarta.validation.Valid;
import java.util.List;
import java.util.stream.Stream;
import java.util.TreeSet;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PathSuggestionService {

    private final PathSuggestionRepository repository;

    public PathSuggestionsResponse listPaths() {
        var paths = repository.findAll().stream().map(PathSuggestion::getPath)
                .sorted(String.CASE_INSENSITIVE_ORDER).toList();
        return new PathSuggestionsResponse(paths);
    }

    @Transactional
    public void remember(@Valid ComparisonRequest request) {
        List<String> candidates = Stream.of(request.firstPath(), request.secondPath())
                .map(this::normalize).filter(path -> !path.isBlank()).toList();
        if (candidates.isEmpty()) {
            return;
        }
        repository.lockForInsert();
        var existing = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        repository.findAll().stream().map(PathSuggestion::getPath).forEach(existing::add);
        var additions = candidates.stream().filter(existing::add).map(PathSuggestion::new).toList();
        if (!additions.isEmpty()) {
            repository.saveAll(additions);
        }
    }

    private String normalize(String value) {
        if (value == null) {
            return "";
        }
        String path = value.strip();
        if (path.length() >= 2 && path.startsWith("\"") && path.endsWith("\"")) {
            path = path.substring(1, path.length() - 1).strip();
        }
        return path.replace('/', '\\');
    }
}
