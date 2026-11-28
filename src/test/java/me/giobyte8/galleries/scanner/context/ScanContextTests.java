package me.giobyte8.galleries.scanner.context;

import me.giobyte8.galleries.scanner.dto.ScanRequest;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ScanContextTests {

    @Test
    void optionsDefaultWithoutContextWhileStatsRemainStrict() {
        assertThat(ScanContext.shouldRefreshMetadata()).isFalse();
        assertThatThrownBy(ScanContext::current)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void bindsRequestAndSeparateStatsOnlyWithinScope() {
        var request = new ScanRequest(UUID.randomUUID(), "images",
                LocalDateTime.now(), true);
        var context = new ScanContext(request);

        ScanContext.runWith(context, () -> {
            assertThat(ScanContext.shouldRefreshMetadata()).isTrue();
            assertThat(ScanContext.current().scanReq()).isEqualTo(request);
            ScanContext.current().stats().incrementNewImages();
            assertThat(ScanContext.current().stats().buildStats()
                    .getNewImages()).isEqualTo(1);
        });

        assertThat(ScanContext.shouldRefreshMetadata()).isFalse();
    }
}
