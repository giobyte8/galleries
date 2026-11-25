package me.giobyte8.galleries.scanner.metadata;

import me.giobyte8.galleries.scanner.config.properties.ScannerProps;
import me.giobyte8.galleries.scanner.exceptions.MediaProcessingException;
import me.giobyte8.galleries.scanner.metadata.reader.ImgDrewMetaReader;
import me.giobyte8.galleries.scanner.metadata.reader.Mp4ExifToolMetaReader;
import me.giobyte8.galleries.scanner.metadata.reader.QuickTimeDrewMetaReader;
import me.giobyte8.galleries.scanner.metadata.dto.CaptureDateTimeSource;
import me.giobyte8.galleries.scanner.metadata.format.DrewFormatDetector;
import me.giobyte8.galleries.scanner.metadata.format.ExifToolFormatDetector;
import me.giobyte8.galleries.scanner.metadata.format.FormatResolverService;
import me.giobyte8.galleries.scanner.metadata.reader.datetime.DateTimeParsersChain;
import me.giobyte8.galleries.scanner.metadata.services.ExifToolService;
import me.giobyte8.galleries.scanner.metrics.MetricsService;
import me.giobyte8.galleries.scanner.services.PathService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class ImageMetaExtractorTests {

    @Spy
    private ObjectMapper jMapper = new ObjectMapper();

    @Mock
    private ScannerProps mScannerProps;

    @Spy
    private ExifToolService etService = new ExifToolService(jMapper);

    @Spy
    private PathService pathService = new PathService(mScannerProps);

    @Spy
    private DrewFormatDetector drewFormatDetector = new DrewFormatDetector();

    @Spy
    private ExifToolFormatDetector etFormatDetector = new ExifToolFormatDetector(etService, pathService);

    @Spy
    private FormatResolverService formatResolverSvc = new FormatResolverService(drewFormatDetector, etFormatDetector);

    @Mock
    private MetricsService metricsSvc;

    @Spy
    private DateTimeParsersChain parsersChain = DateTimeParsersChain.defaultChain();

    @Spy
    private ImgDrewMetaReader imgDrewMetaReader = new ImgDrewMetaReader(parsersChain);

    @Spy
    private Mp4ExifToolMetaReader mp4ExifToolMetaReader = new Mp4ExifToolMetaReader(etService, parsersChain);

    @Spy
    private QuickTimeDrewMetaReader quickTimeDrewMetaReader = new QuickTimeDrewMetaReader();

    @InjectMocks
    private LFSMediaMetaExtractor mExtractor;

    private final Path testContentsRoot = Paths.get(
            "src/test/resources",
            "galleries"
    );

    @Test
    void invalidFile() {
        Path mfAbsPath = pathFor("invalidFile.jpg");
        assertThatThrownBy(() -> mExtractor.extract(mfAbsPath))
                .isInstanceOf(MediaProcessingException.class);
    }

    @Test
    void jpegMetadata()
            throws MediaProcessingException {
        var absPath = pathFor("20220612_133112.jpg");
        var meta = mExtractor.extract(absPath);

        assertThat(meta).isNotNull();

        // Verify capture datetime is Jun 12th, 2022 at 13:31 in -06 timezone
        assertThat(meta.getCaptureDateTime()).isNotNull();
        assertThat(meta.getCaptureDateTime().getYear()).isEqualTo(2022);
        assertThat(meta.getCaptureDateTime().getMonthValue()).isEqualTo(6);
        assertThat(meta.getCaptureDateTime().getDayOfMonth()).isEqualTo(12);
        assertThat(meta.getCaptureDateTime().getHour()).isEqualTo(13);
        assertThat(meta.getCaptureDateTime().getMinute()).isEqualTo(31);
        assertThat(meta.getCaptureDateTime().getOffset().getId())
                .isEqualTo("-06:00");
        assertThat(meta.getCaptureDateTimeSource())
                .isEqualTo(CaptureDateTimeSource.EXIF);
    }

    @Test
    void heicMetadata() throws MediaProcessingException {
        Path absPath = pathFor(
                Path.of("cameras", "iPhone").toString(),
                "2025-03-01T204437_IMG_0121.heic"
        );
        var meta = mExtractor.extract(absPath);

        assertThat(meta).isNotNull();

        assertThat(meta.getCamMaker()).isEqualTo("Apple");
        assertThat(meta.getCamModel()).isEqualTo("iPhone 16 Pro Max");

        assertThat(meta.getGpsLatitude()).isNotNull();
        assertThat(meta.getGpsLongitude()).isNotNull();

        // Verify capture datetime is March 3rd, 2025 at 20:44 in -06 timezone
        assertThat(meta.getCaptureDateTime()).isNotNull();
        assertThat(meta.getCaptureDateTime().getYear()).isEqualTo(2025);
        assertThat(meta.getCaptureDateTime().getMonthValue()).isEqualTo(3);
        assertThat(meta.getCaptureDateTime().getDayOfMonth()).isEqualTo(1);
        assertThat(meta.getCaptureDateTime().getHour()).isEqualTo(20);
        assertThat(meta.getCaptureDateTime().getMinute()).isEqualTo(44);
        assertThat(meta.getCaptureDateTime().getOffset().getId())
                .isEqualTo("-06:00");
    }

    @Test
    void heicInJpgExtension() throws MediaProcessingException {
        Path absPath = pathFor(
                Path.of("cameras", "iPhone").toString(),
                "2025-03-01T204801_IMG_0122_edit.jpg"
        );
        var meta = mExtractor.extract(absPath);

        assertThat(meta).isNotNull();

        assertThat(meta.getCamMaker()).isEqualTo("Apple");
        assertThat(meta.getCamModel()).isEqualTo("iPhone 16 Pro Max");

        assertThat(meta.getGpsLatitude()).isNotNull();
        assertThat(meta.getGpsLongitude()).isNotNull();

        // Verify capture datetime is March 3rd, 2025 at 20:44 in -06 timezone
        assertThat(meta.getCaptureDateTime()).isNotNull();
        assertThat(meta.getCaptureDateTime().getYear()).isEqualTo(2025);
        assertThat(meta.getCaptureDateTime().getMonthValue()).isEqualTo(3);
        assertThat(meta.getCaptureDateTime().getDayOfMonth()).isEqualTo(1);
        assertThat(meta.getCaptureDateTime().getHour()).isEqualTo(20);
        assertThat(meta.getCaptureDateTime().getMinute()).isEqualTo(48);
        assertThat(meta.getCaptureDateTime().getOffset().getId())
                .isEqualTo("-06:00");
    }

    @Test
    void pngMetadata() throws MediaProcessingException {
        Path absPath = pathFor("2025-07-31T132949_IMG_1136.png");
        var meta = mExtractor.extract(absPath);

        assertThat(meta).isNotNull();
        assertThat(meta.getCaptureDateTimeSource())
                .isEqualTo(CaptureDateTimeSource.EXIF);
        assertThat(meta.getCaptureDateTime()).isNotNull();
    }

    @Test
    void webPMetadata() throws MediaProcessingException {
        Path absPath = pathFor("flower.webp");
        var meta = mExtractor.extract(absPath);

        assertThat(meta).isNotNull();
    }

    private Path pathFor(String filename) {
        return pathFor("cameras", filename);
    }

    private Path pathFor(String dir, String filename) {
        return Paths.get(
                testContentsRoot.toAbsolutePath().toString(),
                dir,
                filename
        );
    }
}
