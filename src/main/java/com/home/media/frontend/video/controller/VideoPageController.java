package com.home.media.frontend.video.controller;

import com.home.media.common.exception.InvalidMediaArgumentException;
import com.home.media.common.logging.LogDebug;
import com.home.media.common.logging.LogInfo;
import com.home.media.frontend.video.model.VideoPage;
import com.home.media.video.controller.VideoController;
import com.home.media.video.dto.VideoFilter;
import com.home.media.video.dto.VideoImportRequest;
import com.home.media.video.dto.VideoImportResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/video")
@RequiredArgsConstructor
@LogDebug
@LogInfo
public class VideoPageController {

    private final VideoController videoController;

    @GetMapping
    public ModelAndView catalog(@ModelAttribute VideoFilter filter,
                                @RequestParam(required = false) Long selected,
                                Model model) {
        var outcome = (ImportOutcome) model.getAttribute("importOutcome");
        if (outcome == null) {
            outcome = new ImportOutcome(null, null, null);
        }
        var results = videoController.search(filter);
        var selectedVideo = results.videos().stream().filter(video -> video.id().equals(selected))
                .findFirst().orElse(null);
        return new ModelAndView("video/catalog", "page", new VideoPage(filter, results, selectedVideo,
                outcome.path(), outcome.imported(), outcome.error()));
    }

    @PostMapping("/import")
    public ModelAndView importVideos(@ModelAttribute VideoImportRequest request, RedirectAttributes redirect) {
        try {
            var imported = videoController.importVideos(request);
            redirect.addFlashAttribute("importOutcome", new ImportOutcome(request.path(), imported, null));
        } catch (InvalidMediaArgumentException exception) {
            redirect.addFlashAttribute("importOutcome", new ImportOutcome(request.path(), null, exception.getMessage()));
        }
        return new ModelAndView("redirect:/video");
    }

    public record ImportOutcome(String path, VideoImportResponse imported, String error) {
    }
}
