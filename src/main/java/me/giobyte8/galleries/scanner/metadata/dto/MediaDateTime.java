package me.giobyte8.galleries.scanner.metadata.dto;

import lombok.Builder;
import me.giobyte8.galleries.models.CaptureDateTimeSource;

import java.time.ZonedDateTime;

/**
 * Media files have different datetime values in its metadata:
 * capture datetime, creation datetime, modification datetime, etc.
 * Each of those values may have or not have timezone data.
 * <p>
 * For practicality, we keep the raw value as recovered from media metadata or
 * inferred from its filename, and also the parsed/adjusted datetime with the
 * resolved timezone information.
 * <p>
 * Usually these values should be the same, however, we keep both to handle
 * edge cases appropriately.
 *
 * @param raw Value as returned by metadata reading libraries or the filename
 *            used for inference (no conversion/parsing applied).
 * @param datetime Parsed raw value including timezone info or assuming UTC as
 *                 default if not timezone data was found.
 * @param source Source from which the capture date-time was obtained, or null
 *               when the source is not classified.
 */
@Builder
public record MediaDateTime (
        String raw,
        ZonedDateTime datetime,
        CaptureDateTimeSource source
) {
}
