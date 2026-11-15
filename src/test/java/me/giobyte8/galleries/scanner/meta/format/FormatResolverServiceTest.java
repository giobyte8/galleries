package me.giobyte8.galleries.scanner.meta.format;

import me.giobyte8.galleries.models.MediaFormat;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class FormatResolverServiceTest {

    private final Path path = Path.of("media-file");

    @Test
    void returnsFirstDetectedFormatWithoutCallingLaterDetectors()
            throws Exception {
        var drew = mock(DrewFormatDetector.class);
        var exifTool = mock(ExifToolFormatDetector.class);
        when(drew.forPath(path)).thenReturn(MediaFormat.Jpeg);

        var resolver = new FormatResolverService(drew, exifTool);

        assertThat(resolver.forPath(path)).isEqualTo(MediaFormat.Jpeg);
        verify(drew).forPath(path);
        verifyNoInteractions(exifTool);
    }

    @Test
    void triesNextDetectorWhenFirstReturnsUnknown() throws Exception {
        var drew = mock(DrewFormatDetector.class);
        var exifTool = mock(ExifToolFormatDetector.class);
        when(drew.forPath(path)).thenReturn(MediaFormat.Unknown);
        when(exifTool.forPath(path)).thenReturn(MediaFormat.Mp4);

        var resolver = new FormatResolverService(drew, exifTool);

        assertThat(resolver.forPath(path)).isEqualTo(MediaFormat.Mp4);
        verify(drew).forPath(path);
        verify(exifTool).forPath(path);
    }

    @Test
    void returnsUnknownWhenNoDetectorRecognizesFormat() throws Exception {
        var drew = mock(DrewFormatDetector.class);
        var exifTool = mock(ExifToolFormatDetector.class);
        when(drew.forPath(path)).thenReturn(MediaFormat.Unknown);
        when(exifTool.forPath(path)).thenReturn(MediaFormat.Unknown);

        var resolver = new FormatResolverService(drew, exifTool);

        assertThat(resolver.forPath(path)).isEqualTo(MediaFormat.Unknown);
        verify(drew).forPath(path);
        verify(exifTool).forPath(path);
    }

    @Test
    void returnsUnknownWhenDetectorFails() throws Exception {
        var drew = mock(DrewFormatDetector.class);
        var exifTool = mock(ExifToolFormatDetector.class);
        when(drew.forPath(path)).thenThrow(new IOException("read failed"));

        var resolver = new FormatResolverService(drew, exifTool);

        assertThat(resolver.forPath(path)).isEqualTo(MediaFormat.Unknown);
        verify(drew).forPath(path);
        verifyNoInteractions(exifTool);
    }
}
