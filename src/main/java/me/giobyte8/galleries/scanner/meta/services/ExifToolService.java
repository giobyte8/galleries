package me.giobyte8.galleries.scanner.meta.services;

import lombok.RequiredArgsConstructor;
import me.giobyte8.galleries.scanner.metadata.dto.ExifToolMimeType;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

/// Wraps multiple exiftool commands/subcommands operations
/// into a single Java service
@Service
@RequiredArgsConstructor
public class ExifToolService {
    private final ObjectMapper jMapper;

    public String mimeType(Path absPath)
            throws IOException, InterruptedException {

        // Assembly command:
        // > exiftool -j -fast -"MIME*" <filepath>
        var pb = new ProcessBuilder(
                "exiftool", "-j", "-fast", "-MIME*",
                absPath.toString()
        );

        var process = pb.start();
        try (var is = process.getInputStream()) {
            List<ExifToolMimeType> results = jMapper.readValue(
                    is,
                    new TypeReference<>() {
                    }
            );

            // Usually process will finish almost immediately, but for edge
            // cases we set up a timeout of 5s max, if process doesn't finish
            // in that time window, we throw an exception
            boolean finished = process.waitFor(5, TimeUnit.SECONDS);
            if (!finished || process.exitValue() != 0) {

                // Read error stream for debugging
                String error = new String(process.getErrorStream().readAllBytes());
                throw new IOException("ExifTool failed: " + error);
            }

            // If no results were retrieved by exiftool
            if (CollectionUtils.isEmpty(results)) {
                throw new IOException(
                        "ExifTool returned empty metadata for file: " + absPath
                );
            }

            return results.getFirst().getMimeType();
        }
    }
}
