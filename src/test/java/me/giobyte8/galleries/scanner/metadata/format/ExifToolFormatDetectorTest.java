package me.giobyte8.galleries.scanner.metadata.format;

import me.giobyte8.galleries.models.MediaFormat;
import me.giobyte8.galleries.scanner.metadata.services.ExifToolService;
import me.giobyte8.galleries.scanner.services.PathService;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExifToolFormatDetectorTest {

    private final ExifToolService exifToolService = mock(ExifToolService.class);
    private final PathService pathService = mock(PathService.class);
    private final ExifToolFormatDetector detector = new ExifToolFormatDetector(
            exifToolService,
            pathService
    );
    private final Path path = Path.of("media.mp4");

    @Test
    void recognizesMp4WhenMimeTypeAndExtensionMatch() throws Exception {
        when(exifToolService.mimeType(path)).thenReturn("video/mpeg");
        when(pathService.getExtension(path)).thenReturn("mp4");

        assertThat(detector.forPath(path)).isEqualTo(MediaFormat.Mp4);
    }

    @Test
    void returnsUnknownWhenMimeTypeDoesNotMatch() throws Exception {
        when(exifToolService.mimeType(path)).thenReturn("video/quicktime");
        when(pathService.getExtension(path)).thenReturn("mp4");

        assertThat(detector.forPath(path)).isEqualTo(MediaFormat.Unknown);
    }

    @Test
    void returnsUnknownWhenExtensionDoesNotMatch() throws Exception {
        when(exifToolService.mimeType(path)).thenReturn("video/mpeg");
        when(pathService.getExtension(path)).thenReturn("mov");

        assertThat(detector.forPath(path)).isEqualTo(MediaFormat.Unknown);
    }
}
