package me.giobyte8.galleries.scanner.metadata.format;

import com.drew.imaging.FileType;
import com.drew.imaging.FileTypeDetector;
import me.giobyte8.galleries.models.MediaFormat;
import org.springframework.stereotype.Service;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class DrewFormatDetector implements FormatDetector {

    @Override
    public MediaFormat forPath(Path absPath) throws IOException {
        try (var fIs = new BufferedInputStream(Files.newInputStream(absPath))) {
            FileType fileType = FileTypeDetector.detectFileType(fIs);

            return switch (fileType) {
                case FileType.Jpeg -> MediaFormat.Jpeg;
                case FileType.Png -> MediaFormat.Png;
                case FileType.WebP -> MediaFormat.WebP;
                case FileType.Heif -> MediaFormat.Heic;

                case FileType.Mp4 -> MediaFormat.Mp4;
                case FileType.QuickTime -> MediaFormat.QuickTime;

                default -> MediaFormat.Unknown;
            };
        }
    }
}
