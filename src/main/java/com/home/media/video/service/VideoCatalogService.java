package com.home.media.video.service;

import com.home.media.video.dto.VideoFilter;
import com.home.media.video.dto.VideoSearchResponse;
import com.home.media.video.dto.VideoSummary;
import com.home.media.video.entity.VideoActor;
import com.home.media.video.repository.VideoActorRepository;
import com.home.media.video.repository.VideoParentFolderRepository;
import com.home.media.video.repository.VideoRepository;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VideoCatalogService {

    private final VideoRepository videos;
    private final VideoActorRepository actors;
    private final VideoParentFolderRepository folders;

    @Transactional(readOnly = true)
    public VideoSearchResponse search(VideoFilter filter) {
        var results = videos.search(likePattern(filter.name()), likePattern(filter.actor()),
                        likePattern(filter.parentFolderName())).stream()
                .map(video -> new VideoSummary(video.getId(), video.getName(), video.getParentFolder().getName(),
                        video.getActors().stream().map(VideoActor::getName).sorted().toList()))
                .toList();
        return new VideoSearchResponse(results, actors.findNames(), folders.findNames());
    }

    private String likePattern(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        return "%" + input.strip().toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }
}
