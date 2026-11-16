package me.giobyte8.galleries.scanner.metadata.format;

import lombok.RequiredArgsConstructor;
import me.giobyte8.galleries.models.MediaFormat;
import me.giobyte8.galleries.scanner.metadata.services.ExifToolService;
import me.giobyte8.galleries.scanner.services.PathService;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;

@Service
@RequiredArgsConstructor
public class ExifToolFormatDetector implements FormatDetector {
    private final ExifToolService exifToolSvc;
    private final PathService pathService;

    @Override
    public MediaFormat forPath(Path absPath)
            throws IOException, InterruptedException {
        var mimeType = exifToolSvc.mimeType(absPath);
        var extension = pathService.getExtension(absPath);

        if ("video/mpeg".equals(mimeType) && "mp4".equals(extension)) {
            return MediaFormat.Mp4;
        }

        return MediaFormat.Unknown;
    }
}
