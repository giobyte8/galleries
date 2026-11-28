package me.giobyte8.galleries.scanner.services;

import me.giobyte8.galleries.models.MediaFormat;
import me.giobyte8.galleries.persistence.models.Directory;
import me.giobyte8.galleries.persistence.models.MediaFileStatus;
import me.giobyte8.galleries.persistence.repositories.DirectoryRepository;
import me.giobyte8.galleries.persistence.repositories.ImageRepository;
import me.giobyte8.galleries.persistence.repositories.ScanStatsRepository;
import me.giobyte8.galleries.scanner.BaseIntegrationTest;
import me.giobyte8.galleries.scanner.dto.MFMetadata;
import me.giobyte8.galleries.scanner.dto.ScanRequest;
import me.giobyte8.galleries.scanner.exceptions.MediaProcessingException;
import me.giobyte8.galleries.scanner.metadata.MediaMetaExtractor;
import me.giobyte8.galleries.scanner.thumbnails.ThumbnailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ImageMetadataRefreshTest extends BaseIntegrationTest {

    @Autowired private ScanService scanService;
    @Autowired private DirectoryRepository directories;
    @Autowired private ImageRepository images;
    @Autowired private ScanStatsRepository stats;
    @MockitoBean private MediaMetaExtractor extractor;
    @MockitoBean private ThumbnailsService thumbnails;

    @Test
    void persistsRefreshedMetadataAndStatsWithoutThumbnailRefresh()
            throws Exception {
        seedImages();
        when(extractor.extract(any(Path.class))).thenReturn(metadata("New"));
        var refresh = request(true);

        scanService.scan(refresh);

        var record = stats.findByScanRequestId(refresh.id()).orElseThrow();
        assertThat(record.getUnchangedImages()).isEqualTo(3);
        assertThat(record.getUpdatedImages()).isZero();
        assertThat(record.getImgRefreshedMetadata()).isEqualTo(3);
        assertThat(images.findAll()).hasSize(3)
                .allSatisfy(image -> {
                    assertThat(image.getCameraMaker()).isEqualTo("New");
                    assertThat(image.getStatus()).isEqualTo(
                            MediaFileStatus.AVAILABLE);
                });
        verify(thumbnails, never()).refreshThumbnails(any(Path.class));

        var repeat = request(true);
        scanService.scan(repeat);
        assertThat(stats.findByScanRequestId(repeat.id()).orElseThrow()
                .getImgRefreshedMetadata()).isZero();
    }

    @Test
    void failedRefreshDoesNotDeleteExistingImages() throws Exception {
        seedImages();
        when(extractor.extract(any(Path.class))).thenThrow(
                new MediaProcessingException("failed", new Exception()));
        var refresh = request(true);

        scanService.scan(refresh);

        assertThat(images.findAll()).hasSize(3)
                .allSatisfy(image -> {
                    assertThat(image.getCameraMaker()).isEqualTo("Old");
                    assertThat(image.getStatus()).isEqualTo(
                            MediaFileStatus.AVAILABLE);
                });
        var record = stats.findByScanRequestId(refresh.id()).orElseThrow();
        assertThat(record.getUnchangedImages()).isEqualTo(3);
        assertThat(record.getImgRefreshedMetadata()).isZero();
        verify(thumbnails, never()).deleteThumbnails(any(Path.class));
    }

    private void seedImages() throws Exception {
        directories.save(Directory.builder().path("cameras/iPhone").build());
        when(extractor.extract(any(Path.class))).thenReturn(metadata("Old"));
        scanService.scan(request(false));
        assertThat(images.findAll()).hasSize(3);
    }

    private ScanRequest request(boolean refresh) {
        return new ScanRequest(UUID.randomUUID(), "cameras/iPhone",
                LocalDateTime.now(), refresh);
    }

    private MFMetadata metadata(String camera) {
        return MFMetadata.builder().camMaker(camera)
                .format(MediaFormat.Jpeg).build();
    }
}
