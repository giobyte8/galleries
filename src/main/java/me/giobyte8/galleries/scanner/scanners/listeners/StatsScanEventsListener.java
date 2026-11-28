package me.giobyte8.galleries.scanner.scanners.listeners;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.giobyte8.galleries.persistence.models.Directory;
import me.giobyte8.galleries.persistence.models.Image;
import me.giobyte8.galleries.persistence.models.ScanStatus;
import me.giobyte8.galleries.persistence.models.Video;
import me.giobyte8.galleries.persistence.repositories.ScanStatsRepository;
import me.giobyte8.galleries.scanner.context.ScanContext;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Tracks counters for scan events; lifecycle and persistence trigger are
 * managed by ScanService.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class StatsScanEventsListener implements ScanEventsListener {

    private final ScanStatsRepository scanStatsRepository;

    @Override
    public void onScanStarted() {
        ScanContext.current().stats().startedAt(LocalDateTime.now());
    }

    @Override
    public void onScanCompleted() {
        var ctx = ScanContext.current().stats();
        ctx.completedAt(LocalDateTime.now());
        ctx.status(ScanStatus.COMPLETED);

        var scanStats = ctx.buildStats();
        scanStatsRepository.save(scanStats);
    }

    @Override
    public void onScanStarted(Directory dir) { }

    @Override
    public void onScanCompleted(Directory dir) { }

    @Override
    public void onScanFailed(Directory dir, Exception e) { }

    @Override
    public void onDirFound(Directory parent, Directory dir) {
        ScanContext.current().stats().incrementFoundDirectories();
    }

    @Override
    public void onNewImageFound(Directory parent, Image img) {
        ScanContext.current().stats().incrementNewImages();
    }

    @Override
    public void onUpdatedImageFound(Directory parent, Image img) {
        ScanContext.current().stats().incrementUpdatedImages();
    }

    @Override
    public void onUnchangedImageFound(Directory parent, Image img) {
        ScanContext.current().stats().incrementUnchangedImages();
    }

    @Override
    public void onImgRefreshedMetadata(Directory parent, Image img) {
        var stats = ScanContext.current().stats();
        stats.incrementUnchangedImages();
        stats.incrementImgRefreshedMetadata();
    }

    @Override
    public void onImageNotFound(Directory parent, Image img) {
        ScanContext.current().stats().incrementNotFoundImages();
    }

    @Override
    public void onNewVideoFound(Directory parent, Video video) {
        ScanContext.current().stats().incrementNewVideos();
    }

    @Override
    public void onUpdatedVideoFound(Directory parent, Video video) {
        ScanContext.current().stats().incrementUpdatedVideos();
    }

    @Override
    public void onUnchangedVideoFound(Directory parent, Video video) {
        ScanContext.current().stats().incrementUnchangedVideos();
    }

    @Override
    public void onVideoNotFound(Directory parent, Video video) {
        ScanContext.current().stats().incrementNotFoundVideos();
    }
}
