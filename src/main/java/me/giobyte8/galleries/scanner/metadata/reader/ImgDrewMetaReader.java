package me.giobyte8.galleries.scanner.metadata.reader;

import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.Metadata;
import lombok.RequiredArgsConstructor;
import me.giobyte8.galleries.models.MediaFormat;
import me.giobyte8.galleries.scanner.dto.MFMetadata;
import me.giobyte8.galleries.scanner.metadata.reader.accessor.ImgDrewAccessor;
import me.giobyte8.galleries.scanner.metadata.reader.datetime.DateTimeParsersChain;
import org.springframework.stereotype.Component;

import java.io.BufferedInputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/// Leverages the `metadata-extractor` library to read metadata
/// of supported image files.
@Component
@RequiredArgsConstructor
public class ImgDrewMetaReader implements MetaReader {
    private final DateTimeParsersChain dateTimeParsingSvc;

    @Override
    public MFMetadata read(Path absPath, MediaFormat format) throws Exception {
        try (var fIs = new BufferedInputStream(Files.newInputStream(absPath))) {
            Metadata drewMetadata = ImageMetadataReader.readMetadata(fIs);
            var metaAccessor = new ImgDrewAccessor(
                    format,
                    drewMetadata,
                    absPath.getFileName().toString(),
                    dateTimeParsingSvc
            );

            return metaAccessor.mfMetadata();
        }
    }
}
