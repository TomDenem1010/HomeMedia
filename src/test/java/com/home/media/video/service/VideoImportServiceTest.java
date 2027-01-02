package com.home.media.video.service;

import com.home.media.common.exception.InvalidMediaArgumentException;
import com.home.media.video.dto.VideoImportRequest;
import com.home.media.video.dto.VideoImportResponse;
import com.home.media.video.entity.Video;
import com.home.media.video.entity.VideoActor;
import com.home.media.video.entity.VideoParentFolder;
import com.home.media.video.repository.VideoActorRepository;
import com.home.media.video.repository.VideoParentFolderRepository;
import com.home.media.video.repository.VideoRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiPredicate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class VideoImportServiceTest {
    private VideoActorRepository actors;
    private VideoParentFolderRepository folders;
    private VideoRepository videos;
    private TransactionTemplate transactions;
    private VideoImportService service;
    private Path root;

    @BeforeEach
    void setUp() throws IOException {
        actors = mock(VideoActorRepository.class);
        folders = mock(VideoParentFolderRepository.class);
        videos = mock(VideoRepository.class);
        transactions = mock(TransactionTemplate.class);
        service = new VideoImportService(actors, folders, videos, transactions);
        root = Path.of("").toRealPath();
    }

    @Test
    void rejectsRelativePathWithoutChangingCatalog() {
        assertThrows(InvalidMediaArgumentException.class,
                () -> service.importVideos(new VideoImportRequest("relative/videos")));
        verifyNoInteractions(actors, folders, videos, transactions);
    }

    @Test
    void preservesCatalogWhenScanFails() {
        try (var files = mockStatic(Files.class)) {
            files.when(() -> Files.isDirectory(root)).thenReturn(true);
            files.when(() -> Files.find(eq(root), eq(Integer.MAX_VALUE), any())).thenThrow(new IOException());

            assertThrows(InvalidMediaArgumentException.class,
                    () -> service.importVideos(new VideoImportRequest(root.toString())));
        }
        verifyNoInteractions(actors, folders, videos, transactions);
    }

    @Test
    void importsNestedMp4FilesAndParsesDistinctActorsAndTitles() {
        executeTransactionCallback();
        Path first = root.resolve("archive").resolve("clips").resolve("Bea & Ada & Bea - Sunset - Part 2.MP4");
        Path second = first.resolveSibling("Morning.mp4");
        Path ignored = first.resolveSibling("Outtakes.webm");
        when(folders.save(any(VideoParentFolder.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(actors.save(any(VideoActor.class))).thenAnswer(invocation -> invocation.getArgument(0));

        try (var files = mockStatic(Files.class)) {
            stubScan(files, List.of(first, second, ignored));
            assertEquals(new VideoImportResponse(2, 0),
                    service.importVideos(new VideoImportRequest("  \"" + root + "\"  ")));
        }

        var savedFolder = ArgumentCaptor.forClass(VideoParentFolder.class);
        verify(folders).save(savedFolder.capture());
        var folder = savedFolder.getValue();
        assertEquals("clips", folder.getName());
        assertEquals(first.getParent().toString(), folder.getFullPath());

        var savedVideos = ArgumentCaptor.forClass(Video.class);
        var database = inOrder(videos, actors, folders);
        database.verify(videos).deactivateAll();
        database.verify(actors).deactivateAll();
        database.verify(folders).deactivateAll();
        database.verify(videos, times(2)).save(savedVideos.capture());

        var withActors = savedVideos.getAllValues().getFirst();
        assertEquals("Sunset - Part 2", withActors.getName());
        assertEquals(first.getFileName().toString(), withActors.getFileName());
        assertEquals(List.of("Bea", "Ada"), withActors.getActors().stream().map(VideoActor::getName).toList());
        var withoutActors = savedVideos.getAllValues().getLast();
        assertEquals("Morning", withoutActors.getName());
        assertEquals(Set.of(), withoutActors.getActors());
        verify(actors).findByName("Bea");
    }

    @Test
    void reactivatesExistingVideoFolderAndActorsWithoutInserting() {
        executeTransactionCallback();
        Path file = root.resolve("clips").resolve("Ada - Sunset.mp4");
        var folder = spy(new VideoParentFolder("clips", file.getParent().toString()));
        when(folder.getId()).thenReturn(12L);
        var actor = spy(new VideoActor("Ada"));
        var video = spy(new Video("Sunset", file.getFileName().toString(), folder, Set.of(actor)));
        when(folders.findByFullPathKey(folder.getFullPathKey())).thenReturn(Optional.of(folder));
        when(videos.findByParentFolderIdAndFileName(12L, file.getFileName().toString())).thenReturn(Optional.of(video));

        try (var files = mockStatic(Files.class)) {
            stubScan(files, List.of(file));
            assertEquals(new VideoImportResponse(0, 1), service.importVideos(new VideoImportRequest(root.toString())));
        }

        verify(folder).activate();
        verify(video).activate();
        verify(actor).activate();
        verify(folders, never()).save(any());
        verify(videos, never()).save(any());
        verify(actors, never()).save(any());
    }

    @Test
    void emptyScanDeactivatesCatalogWithoutInsertingAnything() {
        executeTransactionCallback();
        try (var files = mockStatic(Files.class)) {
            stubScan(files, List.of());
            assertEquals(new VideoImportResponse(0, 0), service.importVideos(new VideoImportRequest(root.toString())));
        }

        verify(videos).deactivateAll();
        verify(actors).deactivateAll();
        verify(folders).deactivateAll();
        verify(videos, never()).save(any());
        verify(actors, never()).save(any());
        verify(folders, never()).save(any());
    }

    private void executeTransactionCallback() {
        var status = mock(TransactionStatus.class);
        when(transactions.execute(any())).thenAnswer(invocation -> {
            TransactionCallback<VideoImportResponse> callback = invocation.getArgument(0);
            return callback.doInTransaction(status);
        });
    }

    private void stubScan(MockedStatic<Files> files, List<Path> paths) {
        var regularFile = mock(BasicFileAttributes.class);
        when(regularFile.isRegularFile()).thenReturn(true);
        files.when(() -> Files.isDirectory(root)).thenReturn(true);
        files.when(() -> Files.find(eq(root), eq(Integer.MAX_VALUE), any())).thenAnswer(invocation -> {
            BiPredicate<Path, BasicFileAttributes> matcher = invocation.getArgument(2);
            return paths.stream().filter(path -> matcher.test(path, regularFile));
        });
        for (Path path : paths) {
            files.when(() -> Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)).thenReturn(true);
        }
    }
}
