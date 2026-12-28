package com.home.media.difference.service;

import com.home.media.difference.model.DirectorySnapshot;
import com.home.media.difference.model.FolderFilter;

import java.io.IOException;

public interface LocationScanner {

    boolean supports(String location);

    String accessFailureMessage();

    DirectorySnapshot scan(String location, FolderFilter filter) throws IOException;
}
