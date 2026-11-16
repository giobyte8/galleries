package me.giobyte8.galleries.scanner.metadata.reader;

import lombok.RequiredArgsConstructor;
import me.giobyte8.galleries.models.MediaFormat;
import me.giobyte8.galleries.scanner.dto.MFMetadata;
import me.giobyte8.galleries.scanner.metadata.reader.accessor.Mp4ExifToolAccessor;
import me.giobyte8.galleries.scanner.metadata.services.ExifToolService;
import me.giobyte8.galleries.scanner.metadata.reader.datetime.DateTimeParsersChain;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

/// Leverages `exiftool` commands/subcommands to read metadata
/// of supported media files
@Component
@RequiredArgsConstructor
public class Mp4ExifToolMetaReader implements MetaReader {
    private final ExifToolService etService;
    private final DateTimeParsersChain dateTimeParsingSvc;

    @Override
    public MFMetadata read(Path absPath, MediaFormat format) throws Exception {
        var etMetadata = etService.metadata(absPath);
        var etAccessor = new Mp4ExifToolAccessor(
                format,
                etMetadata,
                dateTimeParsingSvc
        );

        return etAccessor.mfMetadata();
    }
}
