package me.giobyte8.galleries.scanner.metadata.format;

import me.giobyte8.galleries.models.MediaFormat;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class DrewFormatDetectorTest {

    private final DrewFormatDetector detector = new DrewFormatDetector();

    @ParameterizedTest
    @MethodSource("mediaFiles")
    void detectsFormatFromFileContent(
            String resource,
            MediaFormat expectedFormat
    ) throws Exception {
        var path = pathFor(resource);

        assertThat(detector.forPath(path)).isEqualTo(expectedFormat);
    }

    private static Stream<org.junit.jupiter.params.provider.Arguments>
    mediaFiles() {
        return Stream.of(
                arguments("cameras/20220612_133112.jpg", MediaFormat.Jpeg),
                arguments(
                        "cameras/2025-07-31T132949_IMG_1136.png",
                        MediaFormat.Png
                ),
                arguments("cameras/flower.webp", MediaFormat.WebP),
                arguments(
                        "cameras/iPhone/2025-03-01T204437_IMG_0121.heic",
                        MediaFormat.Heic
                ),
                arguments(
                        "cameras/iPhone/2025-03-01T204801_IMG_0122_edit.jpg",
                        MediaFormat.Heic
                ),
                arguments("videos/11 whatsapp.mp4", MediaFormat.Mp4),
                arguments("videos/10 lake_hdr.mov", MediaFormat.QuickTime),
                arguments(
                        "cameras/nonMediaFile.txt",
                        MediaFormat.Unknown
                )
        );
    }

    private Path pathFor(String resource) throws URISyntaxException {
        var resourceUrl = getClass().getResource("/galleries/" + resource);
        return Path.of(resourceUrl.toURI());
    }
}
