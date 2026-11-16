package me.giobyte8.galleries.scanner.metadata.reader;

import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.Metadata;
import me.giobyte8.galleries.models.MediaFormat;
import me.giobyte8.galleries.scanner.dto.MFMetadata;
import me.giobyte8.galleries.scanner.metadata.reader.accessor.QuickTimeDrewAccessor;
import org.springframework.stereotype.Component;

import java.io.BufferedInputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class QuickTimeDrewMetaReader implements MetaReader {

    @Override
    public MFMetadata read(Path absPath, MediaFormat format) throws Exception {
        try (var fIs = new BufferedInputStream(Files.newInputStream(absPath))) {
            Metadata drewMetadata = ImageMetadataReader.readMetadata(fIs);
            var metaAccessor = new QuickTimeDrewAccessor(
                    format,
                    drewMetadata
            );

            return metaAccessor.mfMetadata();
        }
    }
}
