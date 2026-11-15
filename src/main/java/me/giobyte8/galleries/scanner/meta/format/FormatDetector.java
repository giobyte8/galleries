package me.giobyte8.galleries.scanner.meta.format;

import me.giobyte8.galleries.models.MediaFormat;

import java.nio.file.Path;

public interface FormatDetector {

    MediaFormat forPath(Path absPath) throws Exception;
}
