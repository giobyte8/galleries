package me.giobyte8.galleries.scanner.metadata.format;

import lombok.extern.slf4j.Slf4j;
import me.giobyte8.galleries.models.MediaFormat;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.List;

@Service
@Slf4j
public class FormatResolverService {
    private final List<FormatDetector> detectors;

    public FormatResolverService(
            DrewFormatDetector drewFormatResolver,
            ExifToolFormatDetector exifToolFormatResolver
    ) {

        // List determines the order of detection strategies
        this.detectors = List.of(drewFormatResolver, exifToolFormatResolver);
    }

    public MediaFormat forPath(Path absPath) {
        try {
            for (var detector : detectors) {
                var format = detector.forPath(absPath);

                if (format != MediaFormat.Unknown) {
                    return format;
                }
            }

            return MediaFormat.Unknown;
        } catch (Exception e) {
            log.error(
                    "Error while detecting media file format: {}",
                    e.getMessage(),
                    e
            );

            return MediaFormat.Unknown;
        }
    }
}
