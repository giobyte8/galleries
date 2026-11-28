package me.giobyte8.galleries.scanner.scanners;

import me.giobyte8.galleries.persistence.models.Directory;
import me.giobyte8.galleries.persistence.models.Image;
import me.giobyte8.galleries.persistence.models.Video;
import me.giobyte8.galleries.models.MediaFormat;
import me.giobyte8.galleries.scanner.config.properties.ScannerProps;
import me.giobyte8.galleries.scanner.context.ScanContext;
import me.giobyte8.galleries.scanner.dto.Fingerprint;
import me.giobyte8.galleries.scanner.dto.MFMetadata;
import me.giobyte8.galleries.scanner.dto.ScanRequest;
import me.giobyte8.galleries.scanner.exceptions.MediaProcessingException;
import me.giobyte8.galleries.scanner.metadata.MediaMetaExtractor;
import me.giobyte8.galleries.scanner.metrics.MetricsService;
import me.giobyte8.galleries.scanner.scanners.listeners.ScanEventsHub;
import me.giobyte8.galleries.scanner.services.FingerprintService;
import me.giobyte8.galleries.scanner.services.PathService;
import me.giobyte8.galleries.services.ImageService;
import me.giobyte8.galleries.services.VideoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doAnswer;

@ExtendWith(MockitoExtension.class)
class LocalMediaScannerTests {

    @TempDir
    Path tempDir;

    @Mock
    private ScannerProps scannerProps;

    @Mock
    private PathService pathSvc;

    @Mock
    private FingerprintService fingerprintSvc;

    @Mock
    private MediaMetaExtractor mediaMetaExtractor;

    @Mock
    private ImageService imageSvc;

    @Mock
    private VideoService videoSvc;

    @Mock
    private ScanEventsHub eventsHub;

    @Mock
    private MetricsService metricsSvc;

    @InjectMocks
    private LocalMediaScanner scanner;

    @BeforeEach
    void setUp() throws Exception {
        lenient().when(scannerProps.getImageFileExtensions())
                .thenReturn(Set.of("jpg"));
        lenient().when(scannerProps.getVideoFileExtensions())
                .thenReturn(Set.of("mp4"));

        lenient().when(pathSvc.toAbsolute(any(String.class))).thenAnswer(
                invocation -> {
            String relPath = invocation.getArgument(0, String.class);
            if (relPath == null || relPath.isBlank()) {
                return tempDir;
            }
            return tempDir.resolve(relPath);
        });

        lenient().when(pathSvc.toRelative(any(Path.class))).thenAnswer(
                invocation -> {
            Path absPath = invocation.getArgument(0, Path.class);
            return tempDir.relativize(absPath);
        });

        lenient().when(fingerprintSvc.forPath(any(Path.class))).thenReturn(
                Fingerprint.builder()
                        .fileSize(10L)
                        .lastModified(Instant.now())
                        .build()
        );

        lenient().when(imageSvc.findByPath(any(String.class)))
                .thenReturn(Optional.empty());
        lenient().when(videoSvc.findByPath(any(String.class)))
                .thenReturn(Optional.empty());

        lenient().when(mediaMetaExtractor.extract(any(Path.class))).thenReturn(
                MFMetadata.builder().build()
        );
    }

    @Test
    void hiddenImageFilesAreSkipped() throws IOException {
        Files.createFile(tempDir.resolve("visible.jpg"));
        Files.createFile(tempDir.resolve(".hidden.jpg"));

        scanner.scan(rootDir(false));

        verify(eventsHub, times(1)).onNewImageFound(
                any(Directory.class),
                argThat(image -> image.getPath().equals("visible.jpg"))
        );

        verify(eventsHub, never()).onNewImageFound(
                any(Directory.class),
                argThat(image -> image.getPath().equals(".hidden.jpg"))
        );
    }

    @Test
    void hiddenVideoFilesAreSkipped() throws IOException {
        Files.createFile(tempDir.resolve("visible.mp4"));
        Files.createFile(tempDir.resolve(".hidden.mp4"));

        scanner.scan(rootDir(false));

        verify(eventsHub, times(1)).onNewVideoFound(
                any(Directory.class),
                argThat(video -> video.getPath().equals("visible.mp4"))
        );

        verify(eventsHub, never()).onNewVideoFound(
                any(Directory.class),
                argThat(video -> video.getPath().equals(".hidden.mp4"))
        );
    }

    @Test
    void hiddenDirectoriesAreSkipped() throws IOException {
        Files.createDirectory(tempDir.resolve("visible_dir"));
        Files.createDirectory(tempDir.resolve(".hidden_dir"));

        Directory rootDir = rootDir(true);

        scanner.scan(rootDir);

        verify(eventsHub, times(1)).onDirFound(
                eq(rootDir),
                argThat(dir -> dir.getPath().equals("visible_dir"))
        );

        verify(eventsHub, never()).onDirFound(
                eq(rootDir),
                argThat(dir -> dir.getPath().equals(".hidden_dir"))
        );
    }

    @Test
    void refreshesChangedMetadataForAnUnchangedImage() throws Exception {
        var path = Files.createFile(tempDir.resolve("photo.jpg"));
        var modified = Instant.parse("2024-01-01T00:00:00Z");
        var image = Image.builder().path("photo.jpg")
                .fileSize(10L).lastModified(modified)
                .gpsLatitude(1.0).gpsLongitude(2.0)
                .cameraMaker("Old").format(MediaFormat.Jpeg).build();
        when(fingerprintSvc.forPath(path))
                .thenReturn(new Fingerprint(10L, modified));
        when(imageSvc.findByPath("photo.jpg")).thenReturn(Optional.of(image));
        when(mediaMetaExtractor.extract(path)).thenReturn(MFMetadata.builder()
                .camMaker("New").format(MediaFormat.Jpeg).build());

        var request = new ScanRequest(UUID.randomUUID(), "",
                LocalDateTime.now(), true);
        ScanContext.runWith(new ScanContext(request),
                () -> scanner.scan(rootDir(false)));

        verify(eventsHub).onImgRefreshedMetadata(any(), argThat(found ->
                found.getCameraMaker().equals("New")
                        && found.getGpsLatitude().equals(1.0)
                        && found.getGpsLongitude().equals(2.0)));
        verify(eventsHub, never()).onUpdatedImageFound(any(), any());
        verify(eventsHub, never()).onUnchangedImageFound(any(), any());
    }

    @Test
    void unchangedImageWithoutContextDoesNotExtractMetadata() throws Exception {
        var path = Files.createFile(tempDir.resolve("photo.jpg"));
        var image = knownImage(path);

        scanner.scan(rootDir(false));

        verify(eventsHub).onUnchangedImageFound(any(), eq(image));
        verify(mediaMetaExtractor, never()).extract(path);
    }

    @Test
    void equalRefreshedMetadataIsCountedOnlyAsUnchanged() throws Exception {
        var path = Files.createFile(tempDir.resolve("photo.jpg"));
        var image = knownImage(path);
        when(mediaMetaExtractor.extract(path)).thenReturn(MFMetadata.builder()
                .camMaker("Old").format(MediaFormat.Jpeg).build());

        scanWithRefresh(false);

        verify(eventsHub).onUnchangedImageFound(any(), eq(image));
        verify(eventsHub, never()).onImgRefreshedMetadata(any(), any());
    }

    @Test
    void failedRefreshKeepsFoundImageAndItsMetadata() throws Exception {
        var path = Files.createFile(tempDir.resolve("photo.jpg"));
        var image = knownImage(path);
        when(mediaMetaExtractor.extract(path)).thenThrow(
                new MediaProcessingException("failed", new IOException()));

        scanWithRefresh(false);

        verify(eventsHub).onUnchangedImageFound(any(), argThat(found ->
                found == image && found.getCameraMaker().equals("Old")));
        verify(eventsHub, never()).onImgRefreshedMetadata(any(), any());
    }

    @Test
    void refreshFlagDoesNotChangeUnchangedVideoBehavior() throws Exception {
        var path = Files.createFile(tempDir.resolve("video.mp4"));
        var modified = Instant.parse("2024-01-01T00:00:00Z");
        var video = Video.builder().path("video.mp4")
                .fileSize(10L).lastModified(modified).build();
        when(fingerprintSvc.forPath(path))
                .thenReturn(new Fingerprint(10L, modified));
        when(videoSvc.findByPath("video.mp4")).thenReturn(Optional.of(video));

        scanWithRefresh(false);

        verify(eventsHub).onUnchangedVideoFound(any(), eq(video));
        verify(mediaMetaExtractor, never()).extract(path);
    }

    @Test
    void changedFingerprintStillUsesUpdatedImageEvent() throws Exception {
        var path = Files.createFile(tempDir.resolve("photo.jpg"));
        knownImage(path);
        when(fingerprintSvc.forPath(path)).thenReturn(new Fingerprint(20L,
                Instant.parse("2024-01-02T00:00:00Z")));
        when(mediaMetaExtractor.extract(path)).thenReturn(MFMetadata.builder()
                .camMaker("New").format(MediaFormat.Jpeg).build());

        scanWithRefresh(false);

        verify(eventsHub).onUpdatedImageFound(any(), argThat(image ->
                image.getFileSize() == 20L
                        && image.getCameraMaker().equals("New")));
        verify(eventsHub, never()).onImgRefreshedMetadata(any(), any());
    }

    @Test
    void refreshAppliesToRecursivelyDiscoveredImages() throws Exception {
        Files.createDirectory(tempDir.resolve("child"));
        var path = Files.createFile(tempDir.resolve("child/photo.jpg"));
        knownImage(path);
        when(mediaMetaExtractor.extract(path)).thenReturn(MFMetadata.builder()
                .camMaker("New").format(MediaFormat.Jpeg).build());

        scanWithRefresh(true);

        verify(eventsHub).onImgRefreshedMetadata(any(), argThat(image ->
                image.getPath().equals("child/photo.jpg")
                        && image.getCameraMaker().equals("New")));
    }

    @Test
    void overlappingScansKeepDirectoriesWithTheirOwnRequest() throws Exception {
        Files.createDirectory(tempDir.resolve("a"));
        Files.createDirectory(tempDir.resolve("a/child"));
        Files.createDirectory(tempDir.resolve("b"));
        var imagePath = Files.createFile(tempDir.resolve("a/child/photo.jpg"));
        knownImage(imagePath);
        when(mediaMetaExtractor.extract(imagePath)).thenReturn(
                MFMetadata.builder().camMaker("New")
                        .format(MediaFormat.Jpeg).build());

        var firstDirectoryComplete = new CountDownLatch(1);
        var releaseFirst = new CountDownLatch(1);
        doAnswer(invocation -> {
            Directory directory = invocation.getArgument(0);
            if (directory.getPath().equals("a")) {
                firstDirectoryComplete.countDown();
                if (!releaseFirst.await(10, TimeUnit.SECONDS)) {
                    throw new AssertionError("First scan was not released");
                }
            }
            return null;
        }).when(eventsHub).onScanCompleted(any(Directory.class));

        var refresh = new ScanRequest(UUID.randomUUID(), "a",
                LocalDateTime.now(), true);
        var normal = new ScanRequest(UUID.randomUUID(), "b",
                LocalDateTime.now(), false);
        var a = Directory.builder().path("a").recursive(true).build();
        var b = Directory.builder().path("b").recursive(true).build();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = executor.submit(() -> ScanContext.runWith(
                    new ScanContext(refresh), () -> scanner.scan(a)));
            try {
                if (!firstDirectoryComplete.await(10, TimeUnit.SECONDS)) {
                    throw new AssertionError("First scan missed the barrier");
                }
                executor.submit(() -> ScanContext.runWith(
                        new ScanContext(normal), () -> scanner.scan(b)))
                        .get(10, TimeUnit.SECONDS);
            } finally {
                releaseFirst.countDown();
            }
            first.get(10, TimeUnit.SECONDS);
        }

        verify(eventsHub).onImgRefreshedMetadata(any(), argThat(image ->
                image.getPath().equals("a/child/photo.jpg")));
        verify(mediaMetaExtractor).extract(imagePath);
    }

    private Image knownImage(Path path) throws Exception {
        var modified = Instant.parse("2024-01-01T00:00:00Z");
        var relative = tempDir.relativize(path).toString();
        var image = Image.builder().path(relative)
                .fileSize(10L).lastModified(modified)
                .cameraMaker("Old").format(MediaFormat.Jpeg).build();
        when(fingerprintSvc.forPath(path))
                .thenReturn(new Fingerprint(10L, modified));
        when(imageSvc.findByPath(relative)).thenReturn(Optional.of(image));
        return image;
    }

    private void scanWithRefresh(boolean recursive) {
        var request = new ScanRequest(UUID.randomUUID(), "",
                LocalDateTime.now(), true);
        ScanContext.runWith(new ScanContext(request),
                () -> scanner.scan(rootDir(recursive)));
    }

    private Directory rootDir(boolean recursive) {
        return Directory.builder()
                .path("")
                .recursive(recursive)
                .build();
    }
}
