package me.giobyte8.galleries.scanner.metadata;

import me.giobyte8.galleries.scanner.config.properties.ScannerProps;
import me.giobyte8.galleries.scanner.exceptions.MediaProcessingException;
import me.giobyte8.galleries.scanner.metadata.services.ExifToolService;
import me.giobyte8.galleries.scanner.metadata.format.DrewFormatDetector;
import me.giobyte8.galleries.scanner.metadata.format.ExifToolFormatDetector;
import me.giobyte8.galleries.scanner.metadata.format.FormatResolverService;
import me.giobyte8.galleries.scanner.metrics.MetricsService;
import me.giobyte8.galleries.scanner.services.PathService;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;

@Disabled
@ExtendWith(MockitoExtension.class)
public class TroubleshootMetaExtractorTests {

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

    @InjectMocks
    private LFSMediaMetaExtractor extractor;

    private final Path contentPath = Paths.get(
            "src/test/resources/galleries",
            "troubleshoot"
    );

    @Test
    void extractMetadata() throws IOException, MediaProcessingException {
        var path = contentPath.resolve("mariedeemelons_vid_205.mp4");
        var meta = extractor.extract(path);

        assertThat(meta).isNotNull();
    }
}
