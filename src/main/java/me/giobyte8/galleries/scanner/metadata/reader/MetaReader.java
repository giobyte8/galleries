package me.giobyte8.galleries.scanner.metadata.reader;

import me.giobyte8.galleries.models.MediaFormat;
import me.giobyte8.galleries.scanner.dto.MFMetadata;

import java.nio.file.Path;

interface MetaReader {

    /// Reads media file metadata for given absolute path.
    ///
    /// The format is provided by invoker, since invoker needs to resolve
    /// media format to decide wich reader implementation to use.
    MFMetadata read(Path absPath, MediaFormat format) throws Exception;
}
